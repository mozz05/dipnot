package dipnot;

import dipnot.Model.Answer;
import dipnot.Model.Course;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Bağımlılıksız birim testleri: java -cp out dipnot.Tests */
public final class Tests {
    private static int pass, fail;

    private static void check(boolean ok, String name) {
        if (ok) pass++;
        else {
            fail++;
            System.out.println("BAŞARISIZ: " + name);
        }
    }

    public static void main(String[] args) throws Exception {
        text();
        retrieval();
        insights();
        json();
        store();
        studentNotes();
        System.out.println(pass + " geçti, " + fail + " başarısız");
        if (fail > 0) System.exit(1);
    }

    private static void text() {
        check(Text.fold("ÇAĞRI İşlem Işık").equals("cagri islem isik"), "fold: Türkçe harfler ve İ/I");
        check(Text.tokens("Yığın nedir?").equals(java.util.Arrays.asList("yigin")), "tokens: dolgu sözcük atılır, kök alınır");
        check(Text.stem("dugumlerin").equals("dugum"), "stem: ilk 5 harf");
        check(Text.slug("Düğüm yapısı").equals("dugum-yapisi"), "slug");
        check(Text.sentences("Birinci cümle. İkinci cümle! Üçüncü?").size() == 3, "sentences");
    }

    private static void retrieval() {
        Course c = Seed.demoCourse("t");
        check(Retrieval.buildChunks(c).size() == 7, "bölüm sayısı (4 + 3)");

        Answer a = Answerer.answer(c, "Yığın ile kuyruk arasındaki fark nedir?");
        check(a.inScope && a.topicLabel.equals("Yığın ve kuyruk farkı"), "fark sorusu doğru bölüme gider: " + a.topicLabel);
        check(!a.sources.isEmpty() && a.text.contains("[1]"), "cevapta dipnot var");

        Answer b = Answerer.answer(c, "Sondan silmede neden baştan gezmemiz gerekiyor?");
        check(b.inScope && b.topicLabel.equals("Sondan silme"), "sondan silme: " + b.topicLabel);

        Answer out = Answerer.answer(c, "Ağaç veri yapısında dengeleme nasıl yapılır?");
        check(!out.inScope && out.text.equals(Answerer.NOT_IN_NOTES) && out.sources.isEmpty(), "notlarda olmayan 'yok' döner");

        Answer empty = Answerer.answer(new Course("e", "Boş"), "Yığın nedir?");
        check(!empty.inScope, "notsuz derste cevap yok");

        // eşleşmeyen yabancı sözcük kapsamı düşürür
        check(!Answerer.answer(c, "Kuantum bilgisayarlar nasıl çalışır?").inScope, "alakasız soru reddedilir");
    }

    private static void insights() throws Exception {
        check(Insights.struggleScore(1, 1, 0, 40) < 30, "tek öğrenci düşük skor");
        check(Insights.struggleScore(100, 300, 100, 40) <= 100, "skor 100'ü aşmaz");
        check(Insights.struggleScore(8, 20, 5, 40) > Insights.struggleScore(2, 2, 0, 40), "daha çok öğrenci daha yüksek skor");

        Path tmp = Files.createTempFile("dipnot", ".json");
        Files.delete(tmp);
        Store s = Store.open(tmp);
        Course c = s.addDemoCourse();
        s.loadDemoQuestions(c);
        Insights in = Insights.compute(c);
        check(in.questions == 16 && in.students == 15, "16 soru, 15 farklı öğrenci: " + in.questions + "/" + in.students);
        check(in.topics.get(0).label.equals("Düğüm yapısı") || in.topics.get(0).label.equals("Sondan silme"), "en çok zorlanılan konu düğüm/sondan silme: " + in.topics.get(0).label);
        check(!in.uncovered.isEmpty(), "notlarda olmayan sorular kümelenir");
        boolean ag = false;
        for (Insights.Uncovered u : in.uncovered) if (u.count == 2 && u.label.toLowerCase().contains("ağaç")) ag = true;
        check(ag, "iki ağaç sorusu tek kümede");
        check(in.inScopeRate > 0.7 && in.inScopeRate < 0.9, "kapsam oranı: " + in.inScopeRate);

        for (Insights.Recommendation r : in.recommendations) check(r.status.equals("pending"), "öneri onaysız başlar");
        if (!in.recommendations.isEmpty()) {
            String key = in.recommendations.get(0).key;
            s.setApproval(c, key, "approved");
            check(Insights.compute(c).recommendations.get(0).status.equals("approved"), "onay kaydedilir");
            s.setApproval(c, key, "pending");
            check(Insights.compute(c).recommendations.get(0).status.equals("pending"), "onay geri alınır");
        }
        Files.deleteIfExists(tmp);
    }

    private static void json() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("a", "tırnak \" ve \\ ve satır\nsonu ğüşiöç");
        m.put("n", 12.0);
        m.put("f", 0.25);
        m.put("b", Boolean.TRUE);
        m.put("z", null);
        m.put("l", java.util.Arrays.<Object>asList("x", 1.0, new LinkedHashMap<String, Object>()));
        Object back = Json.parse(Json.write(m));
        check(Json.write(back).equals(Json.write(m)), "json gidiş-dönüş");
        boolean threw = false;
        try { Json.parse("{\"a\": }"); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "bozuk json hata verir");
    }

    private static void store() throws Exception {
        Path tmp = Files.createTempFile("dipnot", ".json");
        Files.delete(tmp);
        Store s = Store.open(tmp);
        check(!s.hasTeacherPassword(), "başta parola yok");
        boolean threw = false;
        try { s.setTeacherPassword("kisa".toCharArray()); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "kısa parola reddedilir");
        s.setTeacherPassword("dogru-parola-1".toCharArray());
        check(s.verifyTeacher("dogru-parola-1".toCharArray()) && !s.verifyTeacher("yanlis-parola".toCharArray()), "parola doğrulama");

        Course c = s.addDemoCourse();
        Answer a = Answerer.answer(c, "Yığın nedir?");
        s.addQuestion(c, "Ayşe Yılmaz", "Yığın nedir?", a);

        Store s2 = Store.open(tmp);
        check(s2.verifyTeacher("dogru-parola-1".toCharArray()), "parola yeniden açılışta geçerli");
        check(s2.courses().size() == 1 && s2.courses().get(0).notes.size() == 2, "ders ve notlar korunur");
        List<Model.Question> qs = s2.courses().get(0).questions;
        check(qs.size() == 1 && qs.get(0).inScope, "soru korunur");
        String raw = new String(Files.readAllBytes(tmp), java.nio.charset.StandardCharsets.UTF_8);
        check(!raw.contains("Ayşe") && !raw.contains("Yılmaz") && !raw.contains("dogru-parola-1"), "dosyada öğrenci adı ve parola düz yazı yok");
        check(Store.pseudonym("x", "Ayşe Yılmaz").equals(Store.pseudonym("x", " ayşe yılmaz ")), "takma kod büyük/küçük harf ve boşluktan bağımsız");
        check(!Store.pseudonym("x", "Ayşe").equals(Store.pseudonym("y", "Ayşe")), "takma kod derse özgü");
        Files.deleteIfExists(tmp);
    }

    private static void studentNotes() {
        Model.Note n = new Model.Note("n1", "Yığın", "## Yığın nedir\nSon giren ilk çıkar.\n- push\n- pop\n\n## Kuyruk\nİlk giren ilk çıkar.");
        String h = StudentPanel.noteHtml(n);
        check(h.contains("Yığın nedir") && h.contains("Son giren ilk çıkar."), "öğrenci notu okuyabilir: başlık ve metin görünür");
        check(h.contains("sor:Yığın nedir?") && h.contains("sor:Kuyruk nedir?"), "her bölümün altında 'sor' bağlantısı var");
        check(h.contains("• push"), "madde işaretli satırlar görünür");
        check(StudentPanel.noteHtml(null).contains("henüz not eklenmemiş"), "not yoksa bilgi mesajı");
        check(!StudentPanel.noteHtml(new Model.Note("x", "<b>t</b>", "<script>")).contains("<script>"), "not HTML'i kaçırılır");
    }
}
