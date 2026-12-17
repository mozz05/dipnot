package dipnot;

import dipnot.Model.Course;
import dipnot.Model.Note;

/** Örnek ders ve demo soruları: ekibin yazdığı sentetik içerik, gerçek bir dersin notu ya da öğrenci verisi değildir. */
public final class Seed {
    private Seed() {}

    public static Course demoCourse(String id) {
        Course c = new Course(id, "Veri Yapıları — Hafta 4 (demo)");
        c.enrolled = 40;
        c.instruction = "Önce günlük hayattan kısa bir benzetme kur, sonra tanımı ver. Kod yazma; adımları sözle anlat. "
            + "Öğrenci kafası karışmış gibi görünüyorsa bir sonraki küçük soruyu öner.";
        c.notes.add(new Note("bagli-liste", "Bağlı liste",
            "## Bağlı liste nedir\n"
            + "Bağlı liste, elemanların bellekte ardışık durmak zorunda olmadığı, her elemanın bir sonrakini gösterdiği doğrusal bir veri yapısıdır. "
            + "Dizinin aksine boyutu çalışma sırasında kolayca büyür ve küçülür. Eleman aramak için baştan sona gezmek gerekir.\n\n"
            + "## Düğüm yapısı\n"
            + "Listenin her elemanına düğüm denir. Bir düğümde iki parça vardır: saklanan değer ve bir sonraki düğümün adresi. "
            + "Son düğümün adres kısmı boştur ve listenin bittiğini gösterir.\n\n"
            + "## Başa ekleme\n"
            + "Başa eleman eklemek için yeni bir düğüm oluşturulur, bu düğümün adresi eski ilk düğümü gösterir, sonra liste başı yeni düğüme çevrilir. "
            + "Bu işlem liste ne kadar uzun olursa olsun sabit sürede biter.\n\n"
            + "## Sondan silme\n"
            + "Son elemanı silmek için sondan bir önceki düğüme ulaşmak gerekir; bu yüzden listeyi baştan gezeriz. "
            + "Önceki düğümün adresi boşaltılır ve son düğüm serbest bırakılır. Tek yönlü listede bu işlem eleman sayısı kadar adım sürer."));
        c.notes.add(new Note("yigin-kuyruk", "Yığın ve kuyruk",
            "## Yığın\n"
            + "Yığın (stack) son giren ilk çıkar kuralıyla çalışır. Üst üste konmuş tabaklar gibi, yalnızca en üstteki tabağa erişebilirsin. "
            + "Ekleme işlemine push, çıkarma işlemine pop denir.\n\n"
            + "## Kuyruk\n"
            + "Kuyruk (queue) ilk giren ilk çıkar kuralıyla çalışır. Market kasasındaki sıra gibi, en önce gelen en önce hizmet alır. "
            + "Ekleme sondan, çıkarma baştan yapılır.\n\n"
            + "## Yığın ve kuyruk farkı\n"
            + "İkisi de eleman ekleyip çıkaran veri yapılarıdır; fark çıkış sırasıdır. Yığında en son eklenen ilk çıkar, kuyrukta en önce eklenen ilk çıkar. "
            + "Geri al düğmesi yığına, yazıcı iş sırası kuyruğa örnektir."));
        return c;
    }

    /** {takma öğrenci kodu, soru}. */
    public static final String[][] DEMO_QUESTIONS = {
        {"ogr-01", "Düğüm tam olarak nedir, adres kısmı ne işe yarıyor?"},
        {"ogr-02", "Düğümün adres kısmı boş olunca ne oluyor?"},
        {"ogr-03", "Düğüm yapısını anlamadım, tekrar anlatır mısın?"},
        {"ogr-04", "Son düğüm neden boş adres tutuyor?"},
        {"ogr-05", "Sondan silmede neden baştan gezmemiz gerekiyor?"},
        {"ogr-06", "Sondan silme işlemi kaç adım sürer?"},
        {"ogr-07", "Tek yönlü listede sondan silme neden yavaş?"},
        {"ogr-02", "Sondan silmede önceki düğüme nasıl ulaşıyoruz?"},
        {"ogr-08", "Başa ekleme sabit sürede nasıl bitiyor?"},
        {"ogr-09", "Yığın ile kuyruk arasındaki fark nedir?"},
        {"ogr-10", "Kuyrukta ekleme baştan mı sondan mı yapılır?"},
        {"ogr-11", "Bağlı liste ile dizi arasındaki fark ne?"},
        {"ogr-12", "Ağaç veri yapısında dengeleme nasıl yapılır?"},
        {"ogr-13", "Ağaçlarda dengeleme neden gerekli?"},
        {"ogr-14", "Hash tablosunda çakışma nasıl çözülür?"},
        {"ogr-15", "Yığına eleman eklemeye ne denir?"},
    };
}
