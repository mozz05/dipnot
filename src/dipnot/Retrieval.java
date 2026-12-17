package dipnot;

import dipnot.Model.Course;
import dipnot.Model.Note;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Notları "## Başlık" bölümlerine ayırır ve BM25 ile sıralar. Web sürümündeki lib/retrieve.ts'in sözcük (lexical) kısmıdır;
 * embedding yoktur. "Notlarda yok" kararı kural tabanlıdır: sözcük kapsamı MIN_COVERAGE'ın altındaysa cevap verilmez.
 */
public final class Retrieval {
    private Retrieval() {}

    public static final double MIN_COVERAGE = 0.5;

    public static final class Chunk {
        public final String key, noteTitle, section, text;
        public final List<String> toks;

        Chunk(String key, String noteTitle, String section, String text, List<String> toks) {
            this.key = key;
            this.noteTitle = noteTitle;
            this.section = section;
            this.text = text;
            this.toks = toks;
        }
    }

    public static final class Hit {
        public final Chunk chunk;
        public final double score, coverage;

        Hit(Chunk chunk, double score, double coverage) {
            this.chunk = chunk;
            this.score = score;
            this.coverage = coverage;
        }
    }

    /** Sıralı sonuç: BM25 skoru, kapsam ve (tek sıralama olduğu için) RRF skoru. */
    public static final class Ranked {
        public final Chunk chunk;
        public final double lexical, coverage, fused;

        Ranked(Chunk chunk, double lexical, double coverage, double fused) {
            this.chunk = chunk;
            this.lexical = lexical;
            this.coverage = coverage;
            this.fused = fused;
        }
    }

    private static final Pattern SECTION = Pattern.compile("^##\\s+", Pattern.MULTILINE);

    public static List<Chunk> buildChunks(Course course) {
        List<Chunk> chunks = new ArrayList<Chunk>();
        for (Note note : course.notes) {
            String[] parts = SECTION.split(note.text, -1);
            boolean startsWithHeading = note.text.trim().startsWith("##");
            for (int i = 0; i < parts.length; i++) {
                String body = parts[i].trim();
                if (body.isEmpty()) continue;
                String section = note.title;
                String text = body;
                if (i > 0 || startsWithHeading) {
                    int nl = body.indexOf('\n');
                    section = (nl == -1 ? body : body.substring(0, nl)).trim();
                    text = nl == -1 ? "" : body.substring(nl + 1).trim();
                }
                if (text.isEmpty()) continue;
                // Başlık sözcükleri iki kez sayılır: başlık eşleşmesi daha güçlü bir işaret.
                List<String> toks = new ArrayList<String>(Text.tokens(section));
                toks.addAll(Text.tokens(section));
                toks.addAll(Text.tokens(text));
                chunks.add(new Chunk(note.id + ":" + Text.slug(section), note.title, section, text, toks));
            }
        }
        return chunks;
    }

    public static List<Hit> search(List<Chunk> chunks, String query) {
        List<Hit> out = new ArrayList<Hit>();
        if (chunks.isEmpty()) return out;
        final int n = chunks.size();
        final Map<String, Integer> df = new HashMap<String, Integer>();
        for (Chunk c : chunks) for (String t : new HashSet<String>(c.toks)) df.put(t, df.containsKey(t) ? df.get(t) + 1 : 1);

        // Kısa kök, notlardaki daha uzun bir kökün başıysa o kök kullanılır; kesin eşleşme önceliklidir.
        Set<String> q = new LinkedHashSet<String>();
        for (String t : Text.tokens(query)) q.add(resolve(df, t));
        if (q.isEmpty()) return out;

        double maxIdf = Math.log(1 + (n + 0.5) / 0.5);
        double totalW = 0;
        for (String t : q) totalW += weight(df, n, t, maxIdf);
        double avgLen = 0;
        for (Chunk c : chunks) avgLen += c.toks.size();
        avgLen /= n;
        final double k1 = 1.5, b = 0.75;

        for (Chunk chunk : chunks) {
            Map<String, Integer> tf = new HashMap<String, Integer>();
            for (String t : chunk.toks) tf.put(t, tf.containsKey(t) ? tf.get(t) + 1 : 1);
            double score = 0, covered = 0;
            for (String t : q) {
                Integer f = tf.get(t);
                if (f == null || f == 0) continue;
                covered += weight(df, n, t, maxIdf);
                score += idf(df, n, t) * ((f * (k1 + 1)) / (f + k1 * (1 - b + (b * chunk.toks.size()) / avgLen)));
            }
            if (score > 0) out.add(new Hit(chunk, score, totalW > 0 ? covered / totalW : 0));
        }
        Collections.sort(out, new Comparator<Hit>() {
            public int compare(Hit a, Hit c) {
                return Double.compare(c.score, a.score);
            }
        });
        return out;
    }

    private static String resolve(Map<String, Integer> df, String t) {
        if (df.containsKey(t) || t.length() < 3 || t.length() > 4) return t;
        String best = null;
        for (String c : df.keySet()) if (c.startsWith(t) && (best == null || df.get(c) > df.get(best))) best = c;
        return best != null ? best : t;
    }

    private static double idf(Map<String, Integer> df, int n, String t) {
        int d = df.containsKey(t) ? df.get(t) : 0;
        return Math.log(1 + (n - d + 0.5) / (d + 0.5));
    }

    /** Derste hiç geçmeyen sözcük en bilgilendirici kabul edilir: kapsam oranını düşürür. */
    private static double weight(Map<String, Integer> df, int n, String t, double maxIdf) {
        return df.containsKey(t) ? idf(df, n, t) : maxIdf;
    }

    /** Tüm bölümleri sıralar. Yalnızca sözcük sıralaması olduğundan RRF skoru 1/(60+sıra)'dır. */
    public static List<Ranked> rank(List<Chunk> chunks, String query) {
        final Map<String, Hit> lex = new HashMap<String, Hit>();
        for (Hit h : search(chunks, query)) lex.put(h.chunk.key, h);
        List<Chunk> order = new ArrayList<Chunk>(chunks);
        Collections.sort(order, new Comparator<Chunk>() {
            public int compare(Chunk a, Chunk b) {
                return Double.compare(score(lex, b), score(lex, a));
            }
        });
        List<Ranked> rows = new ArrayList<Ranked>();
        for (int i = 0; i < order.size(); i++) {
            Chunk c = order.get(i);
            Hit h = lex.get(c.key);
            double s = h != null ? h.score : 0;
            rows.add(new Ranked(c, s, h != null ? h.coverage : 0, s > 0 ? 1.0 / (60 + i) : 0));
        }
        return rows;
    }

    private static double score(Map<String, Hit> lex, Chunk c) {
        Hit h = lex.get(c.key);
        return h != null ? h.score : 0;
    }

    /** Bölümden, soruyla en çok örtüşen en fazla iki cümleyi özgün sırasıyla döndürür. */
    public static List<String> pickSentences(String text, String query, int max) {
        final Set<String> q = new HashSet<String>(Text.tokens(query));
        final List<String> list = Text.sentences(text);
        final int[] hits = new int[list.size()];
        List<Integer> idx = new ArrayList<Integer>();
        for (int i = 0; i < list.size(); i++) {
            int c = 0;
            for (String t : Text.tokens(list.get(i))) if (q.contains(t)) c++;
            hits[i] = c;
            idx.add(i);
        }
        Collections.sort(idx, new Comparator<Integer>() {
            public int compare(Integer a, Integer b) {
                return hits[b] != hits[a] ? Integer.compare(hits[b], hits[a]) : Integer.compare(a, b);
            }
        });
        List<Integer> top = new ArrayList<Integer>(idx.subList(0, Math.min(max, idx.size())));
        Collections.sort(top);
        List<String> out = new ArrayList<String>();
        for (int i : top) out.add(list.get(i));
        return out;
    }
}
