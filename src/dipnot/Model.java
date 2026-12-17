package dipnot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Veri sınıfları. Web sürümündeki lib/types.ts'in karşılığı. */
public final class Model {
    private Model() {}

    public static final class Note {
        public String id;
        public String title;
        public String text;

        public Note(String id, String title, String text) {
            this.id = id;
            this.title = title;
            this.text = text;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    public static final class Question {
        /** Takma ad: kişisel veri tutulmaz. */
        public String sid;
        public String text;
        public long ts;
        public String topic; // eşleşen bölüm anahtarı, notlarda yoksa null
        public double confidence;
        public boolean inScope;

        public Question(String sid, String text, long ts, String topic, double confidence, boolean inScope) {
            this.sid = sid;
            this.text = text;
            this.ts = ts;
            this.topic = topic;
            this.confidence = confidence;
            this.inScope = inScope;
        }
    }

    public static final class Course {
        public String id;
        public String title;
        public String instruction = "";
        /** Sınıf mevcudu; Struggle Score ölçeğini belirler. */
        public int enrolled = 30;
        public List<Note> notes = new ArrayList<Note>();
        public List<Question> questions = new ArrayList<Question>();
        /** Öneri anahtarı -> "approved" | "dismissed". */
        public Map<String, String> approvals = new LinkedHashMap<String, String>();

        public Course(String id, String title) {
            this.id = id;
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    public static final class Source {
        public final int n;
        public final String note;
        public final String section;
        public final String excerpt;

        public Source(int n, String note, String section, String excerpt) {
            this.n = n;
            this.note = note;
            this.section = section;
            this.excerpt = excerpt;
        }
    }

    public static final class Answer {
        public final boolean inScope;
        public final String text;
        public final List<Source> sources;
        public final String topic;
        public final String topicLabel;
        public final double confidence;

        public Answer(boolean inScope, String text, List<Source> sources, String topic, String topicLabel, double confidence) {
            this.inScope = inScope;
            this.text = text;
            this.sources = sources;
            this.topic = topic;
            this.topicLabel = topicLabel;
            this.confidence = confidence;
        }
    }
}
