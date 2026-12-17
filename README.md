# Dipnot — Masaüstü (Java)

Dipnot'un tek başına çalışan Java masaüstü sürümü. Web ve mobil sistemden bağımsızdır (ağ, sunucu, veritabanı yok); aynı fikri gösterir: **hocanın notlarından kaynak göstererek cevap, notlarda olmayana "notlarda yok", hocaya isimsiz zorlanma özeti.**

- Java 8+ , yalnızca standart kitaplık (Swing). Dış bağımlılık yok.
- Hoca: ders açar, notları (`## Başlık` bölümleri) yazar/dosyadan alır, **Struggle Score**'lu özet, notlarda olmayan soru kümeleri ve onay isteyen öneriler görür.
- Öğrenci: ders seçer, **hocanın yüklediği notları soldaki bölümden okur**, soru sorar; cevap bölümden seçilen cümlelerdir ve altında dipnot (kaynak bölüm) bulunur. Notun her bölümünün altındaki "Bu bölümü sor" bağlantısı soruyu tek tıkla sorar; "Yalnız seçili notta ara" kutusu işaretliyse cevap sadece okunan nottan aranır.

## Çalıştırma

```powershell
java -jar dist\dipnot.jar
# ya da JDK'sız bilgisayarda: dist\app\Dipnot\Dipnot.exe   (Java gömülüdür, ~75 MB)
```

Veri `~/.dipnot-masaustu/veri.json` dosyasındadır (`-Ddipnot.veri=...` ile değişir). İlk "Hocayım" tıklamasında hoca parolası belirlenir (en az 8 karakter, PBKDF2-SHA256 ile özetlenir). Öğrenciler parolasız girer.

## Derleme ve test

```powershell
.\build.ps1          # derler, 35 birim testi çalıştırır, dist\dipnot.jar üretir
.\build.ps1 -App     # ayrıca jpackage ile Windows uygulama klasörü üretir
```

`build.ps1` önce `desktop-java\.jdk\` içindeki taşınabilir JDK'yı, yoksa PATH'teki `javac`'ı kullanır. Kaynak Java 8 dil düzeyindedir (`--release 8`).

## Yapı

| Dosya | Görev |
| --- | --- |
| `Text` | Türkçe katlama, kaba kök (ilk 5 harf), sözcükleme, cümle bölme |
| `Retrieval` | Notları bölümlere ayırır; BM25 + sözcük kapsamı; cümle seçimi |
| `Answerer` | Kural tabanlı "notlarda var mı" (kapsam ≥ 0,5) ve kaynaklı cevap |
| `Insights` | Struggle Score, notlarda olmayan soruların kümelenmesi, öneriler |
| `Store`, `Json` | JSON dosya deposu, hoca parolası, ders başına takma öğrenci kodu |
| `MainFrame`, `TeacherPanel`, `StudentPanel` (not okuma + soru-cevap), `InsightsView`, `NotesView`, `ClassView`, `Theme` | Swing arayüzü |
| `test/dipnot/Tests.java` | Birim testleri (JUnit gerekmez) |

## Web sürümünden farklar (dürüstçe)

- **Tek bilgisayar.** Hoca ve öğrenci aynı veri dosyasını kullanır; sınıf kodu, ağ üzerinden katılım, e-posta doğrulaması, veli onayı ve hesap silme yoktur. Gerçek bir sınıf için web sürümünü kullan.
- **Anlamsal arama yok.** Web sürümü yerel embedding modeliyle hibrit arama yapar; burada yalnızca sözcük (BM25) vardır. Eş anlamlı sorular ("geri al tuşu" ↔ "geri al düğmesi") kaçabilir; cevap verilmeyen soru "notlarda yok" olur, uydurma cevap üretilmez.
- **Dil modeli yok.** Cevap, bölümden seçilen cümlelerdir.
- **Not aktarma** yalnızca `.txt`/`.md` (UTF-8). PDF, Word ve fotoğraf yok.
- **Öğrenci adı** kaydedilmez; ders kimliğiyle birlikte SHA-256 özetinin ilk 10 karakteri takma kod olur. Ad yazmadan soru sorulmaz (aynı kişinin sorularını isimsiz birleştirmek için).
- Veri dosyası şifrelenmez; bilgisayara erişen herkes sorulan soruları okuyabilir.
- Arayüz yalnızca Türkçedir.
- `dist\app` içindeki `Dipnot.exe` imzasız bir uygulamadır; Windows SmartScreen uyarı gösterebilir.
