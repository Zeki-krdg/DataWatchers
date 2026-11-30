/*
neden hash table veri yapsını kullandık ve neden bağlı listeyi kullandık?..

Projemizde ürünleri ID numaralarına göre hızlı bir şekilde bulabilmek için Hash Table veri yapısını kullandık.
Hash fonksiyonu sayesinde ürün ID'sini bir dizi indeksine dönüştürüyoruz. Böylece arama, ekleme ve silme işlemlerini ortalama O(1) zaman karmaşıklığında gerçekleştirebiliyoruz. 
Aynı indekse birden fazla ürün denk geldiğinde çakışma oluşuyor. Bu problemi çözmek için Separate Chaining yöntemini, yani bağlı liste yapısını kullandık. 
Ayrıca tablo doluluk oranı %75'e ulaştığında Rehash işlemiyle kapasiteyi artırıyoruz. 
Çünkü aynı indekse denk gelen ürünlerin kaybolmasını önlemek ve birden fazla ürünü aynı indeks altında saklayabilmek için Separate Chaining yöntemini kullandık.
Çakışma olduğunda başka bir indekse gitmiyoruz. Aynı indeks altında bağlı listeyi büyütüyoruz.
Aynı indekse gelen ürünleri bağlı liste şeklinde birbirine bağlıyoruz. Kodda sonraki değişkeni ile yeni ürünü mevcut listenin başına bağlıyoruz.
Böylece aynı indekste birden fazla ürünü kayıpsız şekilde tutabiliyoruz.
*/

package veri;

import model.Urun;
import java.util.ArrayList;
import java.util.List;

/**
 * Ürünlerin ID'ye göre O(1) ortalama sürede ekleme, arama ve silme
 * işlemlerini destekleyen özel Hash Table implementasyonu.
 *
 * <p>Çakışma çözümü: Separate Chaining (her slot bir bağlı liste tutar).</p>
 * <p>Yük faktörü 0.75'i aştığında tablo otomatik olarak 2 katına büyür (rehash).</p>
 *
 * <p>Kullanım örneği:</p>
 * <pre>
 *     HashTable tablo = new HashTable();
 *     tablo.ekle(urun.getId(), urun);
 *     Urun bulunan = tablo.bul(101);
 *     tablo.sil(101);
 * </pre>
 *
 * UML: {@code HashTable<K=Integer, V=Urun>}
 */
public class HashTable {

    
    // Sabitler

    /** Tablonun başlangıç kapasitesi (asal sayı seçmek çakışmayı azaltır). */
    private static final int BASLANGIC_KAPASITESI = 17;

    /**
     * Yük faktörü eşiği: (eleman sayısı / kapasite) bu değeri aşınca
     * tablo ikiye katlanarak yeniden yapılandırılır (rehash).
     */
    private static final double YUK_FAKTORU_ESIGI = 0.75;

    // İç sınıf: Entry (Düğüm)

    /**
     * Tek bir anahtar-değer çiftini tutan düğüm.
     * Aynı slot'ta birden fazla Entry olabilir; bu durumda {@code sonraki}
     * ile bağlı liste oluşturulur (Separate Chaining).
     */
    private static class Entry {
        int    anahtar;   // urunId
        Urun   deger;     // Urun nesnesi
        Entry  sonraki;   // aynı slot'taki bir sonraki Entry (null = yok)

        Entry(int anahtar, Urun deger) {
            this.anahtar = anahtar;
            this.deger   = deger;
            this.sonraki = null;
        }
    }

    // Alanlar
    

    /** Hash tablosunun slot dizisi; her eleman bir bağlı liste başıdır. */
    private Entry[] tablo;

    /** Tablodaki toplam eleman (Urun) sayısı. */
    private int boyut;

    /** Şu anki kapasite (slot sayısı). */
    private int kapasite;

    // Kurucu

    /** Varsayılan kapasiteyle boş bir Hash Table oluşturur. */
    public HashTable() {
        this.kapasite = BASLANGIC_KAPASITESI;
        this.tablo    = new Entry[kapasite];
        this.boyut    = 0;
    }

    /**
     * Belirli bir başlangıç kapasitesiyle Hash Table oluşturur.
     *
     * @param baslangicKapasite Tablonun başlangıç slot sayısı (pozitif olmalı)
     */
    public HashTable(int baslangicKapasite) {
        if (baslangicKapasite <= 0) {
            throw new IllegalArgumentException("Kapasite pozitif olmalıdır.");
        }
        this.kapasite = baslangicKapasite;
        this.tablo    = new Entry[kapasite];
        this.boyut    = 0;
    }

    // Ana Hash Fonksiyonu
    

    /**
     * Verilen {@code urunId} için tablodaki slot indeksini hesaplar.
     *
     * <p>Formül: {@code Math.abs(urunId) % kapasite}</p>
     * <p>Math.abs: negatif ID'lerde de geçerli pozitif index üretir.</p>
     *
     * @param urunId Ürün kimliği
     * @return 0 ile (kapasite-1) arasında bir tamsayı
     */
    private int hashIndex(int urunId) {
        return Math.abs(urunId) % kapasite;
    }

    // Temel İşlemler

    /**
     * Tabloya yeni bir ürün ekler veya aynı ID'ye sahip mevcut ürünü günceller.
     *
     * <p>Ortalama zaman karmaşıklığı: <b>O(1)</b></p>
     * <p>Yük faktörü aşılırsa rehash tetiklenir: <b>O(n)</b> (nadiren)</p>
     *
     * @param urunId Ürünün benzersiz kimliği (anahtar)
     * @param urun   Eklenecek / güncellenecek Urun nesnesi
     * @throws IllegalArgumentException urun null ise
     */
    public void ekle(int urunId, Urun urun) {
        if (urun == null) {
            throw new IllegalArgumentException("Eklenecek ürün null olamaz.");
        }

        // Yük faktörü kontrolü: dolmak üzereyse büyüt
        if ((double) boyut / kapasite >= YUK_FAKTORU_ESIGI) {
            rehash();
        }

        int index = hashIndex(urunId);
        Entry mevcutBas = tablo[index];

        // Aynı anahtar zaten var mı? → Güncelle
        Entry gezici = mevcutBas;
        while (gezici != null) {
            if (gezici.anahtar == urunId) {
                gezici.deger = urun; // güncelle, yeni eleman eklenmiyor
                return;
            }
            gezici = gezici.sonraki;
        }

        // Yeni Entry'yi listenin başına ekle (başa ekleme O(1)'dir)
        Entry yeni = new Entry(urunId, urun);
        yeni.sonraki = mevcutBas;
        tablo[index] = yeni;
        boyut++;
    }

    /**
     * Verilen ID'ye sahip ürünü döndürür; bulunamazsa {@code null} döner.
     *
     * <p>Ortalama zaman karmaşıklığı: <b>O(1)</b></p>
     *
     * @param urunId Aranacak ürünün kimliği
     * @return Bulunan {@link Urun} nesnesi ya da {@code null}
     */
    public Urun bul(int urunId) {
        int index = hashIndex(urunId);
        Entry gezici = tablo[index];

        while (gezici != null) {
            if (gezici.anahtar == urunId) {
                return gezici.deger;
            }
            gezici = gezici.sonraki;
        }
        return null; // bulunamadı
    }

    /**
     * Verilen ID'ye sahip ürünü tablodan siler ve siler ise silen ürünü döner.
     * Ürün bulunamazsa {@code null} döner.
     *
     * <p>Ortalama zaman karmaşıklığı: <b>O(1)</b></p>
     *
     * @param urunId Silinecek ürünün kimliği
     * @return Silinen {@link Urun} nesnesi ya da {@code null}
     */
    public Urun sil(int urunId) {
        int index = hashIndex(urunId);
        Entry onceki = null;
        Entry gezici = tablo[index];

        while (gezici != null) {
            if (gezici.anahtar == urunId) {
                // Bulduk: bağlantıyı kopar
                if (onceki == null) {
                    // Silinen ilk düğümdü: slot başını güncelle
                    tablo[index] = gezici.sonraki;
                } else {
                    // Ortadaki veya sondaki düğüm: öncekini atlatır
                    onceki.sonraki = gezici.sonraki;
                }
                boyut--;
                return gezici.deger;
            }
            onceki = gezici;
            gezici = gezici.sonraki;
        }
        return null; // bulunamadı
    }

    // Yardımcı Metotlar

    /**
     * Tablonun belirtilen ID'ye sahip bir ürün içerip içermediğini döner.
     *
     * @param urunId Kontrol edilecek kimlik
     * @return {@code true} ise ürün tabloda mevcuttur
     */
    public boolean icerir(int urunId) {
        return bul(urunId) != null;
    }

    /**
     * Tablodaki toplam ürün sayısını döner.
     *
     * @return Eleman sayısı
     */
    public int boyut() {
        return boyut;
    }

    /**
     * Tablonun boş olup olmadığını döner.
     *
     * @return {@code true} ise tablo boştur
     */
    public boolean bosmu() {
        return boyut == 0;
    }

    /**
     * Tablodaki tüm ürünleri bir {@link List} olarak döner.
     * Ekleme sırasına göre sıralı değildir.
     *
     * <p>Zaman karmaşıklığı: O(n + kapasite)</p>
     *
     * @return Tüm {@link Urun} nesnelerinin listesi
     */
    public List<Urun> hepsiniAl() {
        List<Urun> liste = new ArrayList<>(boyut);
        for (Entry bas : tablo) {
            Entry gezici = bas;
            while (gezici != null) {
                liste.add(gezici.deger);
                gezici = gezici.sonraki;
            }
        }
        return liste;
    }

    /**
     * Tablonun tüm içeriğini temizler.
     * Kapasite korunur; sadece elemanlar silinir.
     */
    public void temizle() {
        tablo = new Entry[kapasite];
        boyut = 0;
    }

    // Rehash (Yeniden Yapılandırma)

    /**
     * Yük faktörü eşiği aşıldığında çağrılır.
     * Kapasiteyi yaklaşık 2 katına çıkarır ve tüm elemanları yeni tabloya taşır.
     *
     * <p>Zaman karmaşıklığı: O(n) — amortize olarak nadiren çalışır.</p>
     */
    private void rehash() {
        int eskiKapasite   = kapasite;
        Entry[] eskiTablo  = tablo;

        // Yeni kapasite: yaklaşık 2× — asal sayı tercih edilir
        kapasite = sonrakiAsal(eskiKapasite * 2);
        tablo    = new Entry[kapasite];
        boyut    = 0; // ekle() tekrar artıracak

        // Eski tablodan tüm Entry'leri yeni tabloya aktar
        for (int i = 0; i < eskiKapasite; i++) {
            Entry gezici = eskiTablo[i];
            while (gezici != null) {
                ekle(gezici.anahtar, gezici.deger);
                gezici = gezici.sonraki;
            }
        }
    }

    /**
     * Verilen sayıdan büyük veya eşit ilk asal sayıyı bulur.
     * Rehash sırasında çakışma olasılığını düşürmek için kullanılır.
     *
     * @param sayi Başlangıç değeri
     * @return {@code sayi} veya daha büyük ilk asal sayı
     */
    private int sonrakiAsal(int sayi) {
        if (sayi <= 2) return 2;
        int aday = (sayi % 2 == 0) ? sayi + 1 : sayi;
        while (!asalMi(aday)) {
            aday += 2;
        }
        return aday;
    }

    /**
     * Basit asal sayı testi (kapasite küçük olduğu için yeterlidir).
     *
     * @param n Test edilecek sayı
     * @return {@code true} ise {@code n} asaldır
     */
    private boolean asalMi(int n) {
        if (n < 2)  return false;
        if (n == 2) return true;
        if (n % 2 == 0) return false;
        for (int i = 3; (long) i * i <= n; i += 2) {
            if (n % i == 0) return false;
        }
        return true;
    }

    // Teşhis / Debug
    

    /**
     * Tablonun mevcut durumunu konsola yazar.
     * Her slot'taki Entry zincirini gösterir.
     * Sadece geliştirme/test aşamasında kullanılması önerilir.
     */
    public void yazdir() {
        System.out.println("=== Hash Table Durumu ===");
        System.out.println("Kapasite : " + kapasite);
        System.out.println("Boyut    : " + boyut);
        System.out.printf("Yük F.   : %.2f%n", (double) boyut / kapasite);
        System.out.println("-------------------------");
        for (int i = 0; i < kapasite; i++) {
            if (tablo[i] != null) {
                System.out.print("Slot[" + i + "]: ");
                Entry gezici = tablo[i];
                while (gezici != null) {
                    System.out.print("[ID:" + gezici.anahtar + " " + gezici.deger.getAd() + "] → ");
                    gezici = gezici.sonraki;
                }
                System.out.println("null");
            }
        }
        System.out.println("=========================");
    }

    @Override
    public String toString() {
        return "HashTable{boyut=" + boyut + ", kapasite=" + kapasite +
               ", yukFaktoru=" + String.format("%.2f", (double) boyut / kapasite) + "}";
    }
}
