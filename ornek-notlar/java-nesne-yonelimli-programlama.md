## Sınıf ve nesne
Sınıf, nesnelerin ortak özelliklerini ve davranışlarını tanımlayan bir kalıptır. Nesne, bu kalıptan new anahtar sözcüğüyle üretilen somut bir örnektir. Sınıfın içindeki değişkenlere alan, işlevlere metot denir. Örneğin Ogrenci sınıfında ad ve numara alandır, notHesapla ise metottur.

## Yapıcı metot
Yapıcı metot, nesne new ile oluşturulurken otomatik çalışır ve alanlara ilk değerlerini verir. Adı sınıfın adıyla aynıdır ve dönüş türü yazılmaz. Sınıfa hiç yapıcı yazılmazsa Java parametresiz boş bir yapıcıyı kendisi ekler. Aynı sınıfta farklı parametreli birden çok yapıcı yazılabilir, buna yapıcı aşırı yükleme denir.

## Kapsülleme
Kapsülleme, alanları dışarıdan doğrudan erişime kapatıp yalnızca metotlarla kullanıma açmaktır. Alanlar private yapılır, okuma için getter ve yazma için setter metotları verilir. Böylece setter içinde geçersiz değerler engellenebilir. Örneğin yaş alanına eksi bir değer atanmasına izin verilmez.

## Kalıtım
Kalıtım, bir sınıfın başka bir sınıfın alan ve metotlarını extends anahtar sözcüğüyle devralmasıdır. Devralan sınıfa alt sınıf, devralınan sınıfa üst sınıf denir. Java'da bir sınıf yalnızca tek bir sınıftan kalıtım alabilir. Alt sınıf, üst sınıfın yapıcısını super çağrısıyla çalıştırır.

## Soyut sınıf ve arayüz
Soyut sınıf abstract anahtar sözcüğüyle tanımlanır ve doğrudan nesnesi üretilemez. İçinde gövdesiz soyut metotlar bulunabilir, bunları alt sınıf yazmak zorundadır. Arayüz ise interface ile tanımlanan bir davranış sözleşmesidir ve bir sınıf implements ile birden çok arayüzü uygulayabilir. Tek kalıtım sınırı bu yüzden arayüzlerle aşılır.

## Çok biçimlilik
Çok biçimlilik, üst sınıf türündeki bir değişkenin alt sınıf nesnelerini tutabilmesi ve aynı metot çağrısının nesnenin gerçek türüne göre farklı davranmasıdır. Alt sınıfın üst sınıftaki bir metodu yeniden yazmasına override denir. Hangi metodun çalışacağı program çalışırken nesnenin türüne bakılarak seçilir. Örneğin Sekil türündeki bir listede Daire ve Kare nesneleri tutulup hepsinin alanHesapla metodu çağrılabilir.

## İstisna yönetimi
İstisna, program çalışırken oluşan ve normal akışı bozan hatalı durumdur. try bloğuna riskli kod yazılır, hata olursa catch bloğu çalışır, finally bloğu ise hata olsun olmasın her zaman çalışır. Kontrol edilen istisnalar derleyici tarafından zorunlu tutulur ve throws ile bildirilir. Sıfıra bölme gibi hatalar ise çalışma zamanı istisnasıdır ve zorunlu yakalanmaz.

## ArrayList ve HashMap
ArrayList, boyutu gerektiğinde büyüyen dizi tabanlı bir listedir ve elemanlara indeksle hızlıca erişilir. HashMap, anahtar ve değer çiftlerini tutar ve anahtarla arama ortalama olarak sabit sürede yapılır. HashMap'te aynı anahtar ikinci kez eklenirse eski değerin üzerine yazılır. Her iki yapı da koleksiyon çerçevesinin parçasıdır ve generic türle kullanılır, örneğin ArrayList of String.
