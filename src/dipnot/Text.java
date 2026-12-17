package dipnot;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Metin işleme: Türkçe katlama, kaba kök (ilk 5 harf), sözcükleme, cümle bölme. Web sürümündeki lib/text.ts'in karşılığı. */
public final class Text {
    private Text() {}

    private static final Map<Character, Character> MAP = new HashMap<Character, Character>();
    static {
        String from = "ığüşöçâîû"; // ı ğ ü ş ö ç â î û
        String to = "igusocaiu";
        for (int i = 0; i < from.length(); i++) MAP.put(from.charAt(i), to.charAt(i));
    }

    private static final Set<String> STOP = new HashSet<String>(Arrays.asList((
        "ne nedir neden nasil nicin hangi kim kime mi mu midir mudur icin ile ve veya ama fakat bir bu su o da de ki gibi "
        + "daha cok en var yok olur olarak olan ise ya hem hic her biraz lutfen acaba sence anlamadim anlatir misin "
        + "anlatabilir miyim misiniz musun the a an of is are what how why does do to in on for and or "
        + "tam tamamen aslinda kisaca tekrar anlat acikl yarar yariy ornek orneg arasi gerek olunc oluyo oldu olmu "
        + "demek kac kactir kacti neyden olmak olusur olusu ister istenir").split(" ")));

    private static final Pattern WORD = Pattern.compile("[a-z0-9]+");
    private static final Pattern MARKS = Pattern.compile("[\\u0300-\\u036f]");

    public static String fold(String s) {
        String lower = s.toLowerCase(new Locale("tr", "TR"));
        StringBuilder sb = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            Character m = MAP.get(lower.charAt(i));
            sb.append(m != null ? m.charValue() : lower.charAt(i));
        }
        return MARKS.matcher(Normalizer.normalize(sb.toString(), Normalizer.Form.NFKD)).replaceAll("");
    }

    /** Türkçe ekler için kaba kök: ilk 5 harf. */
    public static String stem(String w) {
        return w.length() > 5 ? w.substring(0, 5) : w;
    }

    public static List<String> tokens(String s) {
        List<String> out = new ArrayList<String>();
        Matcher m = WORD.matcher(fold(s));
        while (m.find()) {
            String w = m.group();
            String st = stem(w);
            if (w.length() < 2 || STOP.contains(w) || STOP.contains(st)) continue;
            out.add(st);
        }
        return out;
    }

    public static String slug(String s) {
        String r = fold(s).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return r.isEmpty() ? "bolum" : r;
    }

    public static List<String> sentences(String s) {
        List<String> out = new ArrayList<String>();
        for (String x : s.replaceAll("\\s+", " ").split("(?<=[.!?])\\s+")) {
            String t = x.trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }
}
