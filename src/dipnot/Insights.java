package dipnot;

import dipnot.Model.Course;
import dipnot.Model.Question;
import dipnot.Retrieval.Chunk;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Struggle Score, "notlarda olmayan" kümeleri ve hoca onayına giden öneriler. Web sürümündeki lib/insights.ts'in karşılığı. */
public final class Insights {
    public static final double LOW_CONFIDENCE = 0.7;
    public static final int RECOMMEND_FROM = 25;

    public static final class Topic {
        public String key, label, note;
        public int asks, students, lowConfidence, score;
        public List<String> examples = new ArrayList<String>();
    }

    public static final class Uncovered {
        public String label;
        public int count, students;
        public List<String> examples = new ArrayList<String>();
    }

    public static final class Recommendation {
        public String key, label, text, status; // pending | approved | dismissed
        public int students, asks;
    }

    public int questions, students;
    public double inScopeRate;
    public List<Topic> topics = new ArrayList<Topic>();
    public List<Uncovered> uncovered = new ArrayList<Uncovered>();
    public List<Recommendation> recommendations = new ArrayList<Recommendation>();

    /**
     * Struggle Score (0–100): kaç farklı öğrencinin takıldığı, aynı öğrencinin kaç kez geri döndüğü ve cevabın ne kadar
     * belirsiz kaldığı. Sınıf büyüklüğüne göre ölçeklenir ve doygunluğa gider; tek öğrenci 100 üretemez.
     */
    public static int struggleScore(int students, int asks, int lowConfidence, int enrolled) {
        double repeats = asks - students;
        double raw = students + 0.5 * repeats + 0.5 * lowConfidence;
        double k = Math.max(3, enrolled * 0.2);
        return (int) Math.round(100 * (1 - Math.exp(-raw / k)));
    }

    private static double jaccard(Set<String> a, Set<String> b) {
        int inter = 0;
        for (String x : a) if (b.contains(x)) inter++;
        int union = a.size() + b.size() - inter;
        return inter / (double) (union == 0 ? 1 : union);
    }

    private static int distinctStudents(List<Question> qs) {
        Set<String> s = new HashSet<String>();
        for (Question q : qs) s.add(q.sid);
        return s.size();
    }

    public static Insights compute(Course course) {
        Insights r = new Insights();
        List<Chunk> chunks = Retrieval.buildChunks(course);
        Map<String, Chunk> byKey = new HashMap<String, Chunk>();
        for (Chunk c : chunks) byKey.put(c.key, c);

        r.questions = course.questions.size();
        r.students = distinctStudents(course.questions);
        int in = 0;
        for (Question q : course.questions) if (q.inScope) in++;
        r.inScopeRate = course.questions.isEmpty() ? 1 : in / (double) course.questions.size();

        Map<String, List<Question>> grouped = new LinkedHashMap<String, List<Question>>();
        for (Question q : course.questions) {
            if (!q.inScope || q.topic == null || !byKey.containsKey(q.topic)) continue;
            if (!grouped.containsKey(q.topic)) grouped.put(q.topic, new ArrayList<Question>());
            grouped.get(q.topic).add(q);
        }
        for (Map.Entry<String, List<Question>> e : grouped.entrySet()) {
            Chunk c = byKey.get(e.getKey());
            List<Question> qs = e.getValue();
            Topic t = new Topic();
            t.key = e.getKey();
            t.label = c.section;
            t.note = c.noteTitle;
            t.asks = qs.size();
            t.students = distinctStudents(qs);
            for (Question q : qs) if (q.confidence < LOW_CONFIDENCE) t.lowConfidence++;
            t.score = struggleScore(t.students, t.asks, t.lowConfidence, course.enrolled);
            for (int i = Math.max(0, qs.size() - 3); i < qs.size(); i++) t.examples.add(qs.get(i).text);
            r.topics.add(t);
        }
        Collections.sort(r.topics, new Comparator<Topic>() {
            public int compare(Topic a, Topic b) {
                return a.score != b.score ? Integer.compare(b.score, a.score) : Integer.compare(b.students, a.students);
            }
        });

        // Notlarda karşılığı olmayan sorular: sözcük örtüşmesine göre gruplanır (4 harflik önek).
        List<Set<String>> clusterToks = new ArrayList<Set<String>>();
        List<List<Question>> clusters = new ArrayList<List<Question>>();
        for (Question q : course.questions) {
            if (q.inScope) continue;
            Set<String> t = new HashSet<String>();
            for (String w : Text.tokens(q.text)) t.add(w.length() > 4 ? w.substring(0, 4) : w);
            int hit = -1;
            for (int i = 0; i < clusters.size() && hit < 0; i++) if (jaccard(clusterToks.get(i), t) >= 0.3) hit = i;
            if (hit >= 0) {
                clusters.get(hit).add(q);
                clusterToks.get(hit).addAll(t);
            } else {
                clusterToks.add(t);
                List<Question> l = new ArrayList<Question>();
                l.add(q);
                clusters.add(l);
            }
        }
        for (List<Question> c : clusters) {
            Uncovered u = new Uncovered();
            u.label = c.get(0).text.replaceAll("[?.!]+$", "");
            u.count = c.size();
            u.students = distinctStudents(c);
            for (int i = 0; i < Math.min(3, c.size()); i++) u.examples.add(c.get(i).text);
            r.uncovered.add(u);
        }
        Collections.sort(r.uncovered, new Comparator<Uncovered>() {
            public int compare(Uncovered a, Uncovered b) {
                return Integer.compare(b.count, a.count);
            }
        });

        // Öneriler hocaya sunulur; hiçbiri onaysız uygulanmış sayılmaz.
        for (Topic t : r.topics) {
            if (t.score < RECOMMEND_FROM || r.recommendations.size() >= 3) continue;
            Recommendation rec = new Recommendation();
            rec.key = t.key;
            rec.label = t.label;
            rec.students = t.students;
            rec.asks = t.asks;
            String st = course.approvals.get(t.key);
            rec.status = st == null ? "pending" : st;
            rec.text = "“" + t.label + "” konusunda " + t.students + " öğrenci toplam " + t.asks
                + " soru sordu. Bir sonraki derste bu bölümü 5 dakikalık bir örnekle yeniden anlatmayı düşün.";
            r.recommendations.add(rec);
        }
        return r;
    }
}
