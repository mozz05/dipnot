package dipnot;

import dipnot.Model.Answer;
import dipnot.Model.Course;
import dipnot.Model.Source;
import dipnot.Retrieval.Chunk;
import dipnot.Retrieval.Ranked;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Cevap yalnızca notlardan gelir; dil modeli yoktur. Kapsam eşiğinin altındaki soru "notlarda yok" olur.
 * Web sürümündeki lib/answer.ts'in dış servissiz (extractive) yoludur.
 */
public final class Answerer {
    private Answerer() {}

    public static final String NOT_IN_NOTES =
        "Bu soruyu hocanın onaylı notlarında bulamadım. Soru, kimin sorduğu belirtilmeden hocana iletildi.";

    private static Answer outOfScope(double confidence) {
        return new Answer(false, NOT_IN_NOTES, Collections.<Source>emptyList(), null, null, confidence);
    }

    public static Answer answer(Course course, String question) {
        List<Chunk> chunks = Retrieval.buildChunks(course);
        if (chunks.isEmpty()) return outOfScope(0);
        List<Ranked> ranked = Retrieval.rank(chunks, question);
        Ranked top = ranked.get(0);
        if (top.coverage < Retrieval.MIN_COVERAGE) return outOfScope(top.coverage);

        // İlk bölüme yakın skorlu ikinci bölüm de yeterince örtüşüyorsa kaynak olarak eklenir.
        List<Ranked> used = new ArrayList<Ranked>();
        used.add(top);
        if (ranked.size() > 1) {
            Ranked second = ranked.get(1);
            if (second.fused >= top.fused * 0.8 && second.coverage >= Retrieval.MIN_COVERAGE) used.add(second);
        }
        List<Source> sources = new ArrayList<Source>();
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < used.size(); i++) {
            Chunk c = used.get(i).chunk;
            String ex = c.text.length() > 420 ? c.text.substring(0, 417).trim() + "…" : c.text;
            sources.add(new Source(i + 1, c.noteTitle, c.section, ex));
            // Dipnot bölümün kendisidir (doğrulanabilir kanıt); cevap metni bölümden seçilen cümlelerdir.
            if (i > 0) text.append(' ');
            text.append(String.join(" ", Retrieval.pickSentences(c.text, question, 2))).append(" [").append(i + 1).append(']');
        }
        return new Answer(true, text.toString(), sources, top.chunk.key, top.chunk.section, top.coverage);
    }
}
