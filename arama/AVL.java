package arama;

import java.util.ArrayList;
import java.util.List;

public class AVL{

    // AVL ağacında her ürün bir düğümde tutulur.
    private static class UrunDugumu {
        String ad;
        double fiyat;
        int miktar;
        UrunDugumu sol;
        UrunDugumu sag;
        int yukseklik;

        UrunDugumu(String ad, double fiyat, int miktar) {
            this.ad = ad;
            this.fiyat = fiyat;
            this.miktar = miktar;
            this.yukseklik = 1;
        }
    }

    // AVL ağacının başlangıç düğümü.
    private UrunDugumu kok;

    // Yeni nesne oluşturulunca ağaç boş başlar.
    public AVL() {
        kok = null;
    }

    // Ürün ekler; aynı adlı ve aynı fiyatlı ürün varsa miktarını günceller.
    public void ekleVeyaGuncelle(String ad, double fiyat, int miktar) {
        if (ad == null || ad.trim().isEmpty()) {
            throw new IllegalArgumentException("Ürün adı boş olamaz.");
        }

        if (fiyat < 0 || Double.isNaN(fiyat) || Double.isInfinite(fiyat)) {
            throw new IllegalArgumentException("Fiyat geçerli ve negatif olmayan bir sayı olmalıdır.");
        }

        if (miktar < 0) {
            throw new IllegalArgumentException("Stok miktarı negatif olamaz.");
        }

        String temizAd = ad.trim();
        UrunDugumu mevcutUrun = adaGoreAra(kok, temizAd);

        if (mevcutUrun != null) {
            if (Double.compare(mevcutUrun.fiyat, fiyat) != 0) {
                throw new IllegalArgumentException(
                        "Bu ürün adı kayıtlı; fiyatını değiştirmek için önce silme işlemi gerekir."
                );
            }

            mevcutUrun.miktar = miktar;
            return;
        }

        kok = ekle(kok, temizAd, fiyat, miktar);
    }

    // Aynı adlı farklı ID/fiyatlı ürünleri kaybetmeden fiyata göre dengeli ağaca ekler.
    public void ekleFiyatla(String ad, double fiyat, int miktar) {
        if (ad == null || ad.trim().isEmpty()) {
            throw new IllegalArgumentException("Ürün adı boş olamaz.");
        }
        if (fiyat < 0 || Double.isNaN(fiyat) || Double.isInfinite(fiyat)) {
            throw new IllegalArgumentException("Fiyat geçerli ve negatif olmayan bir sayı olmalıdır.");
        }
        if (miktar < 0) {
            throw new IllegalArgumentException("Stok miktarı negatif olamaz.");
        }
        kok = ekle(kok, ad.trim(), fiyat, miktar);
    }

    // Ürünü fiyatına göre uygun konuma ekler ve ağacı dengeler.
    private UrunDugumu ekle(UrunDugumu dugum, String ad, double fiyat, int miktar) {
        if (dugum == null) {
            return new UrunDugumu(ad, fiyat, miktar);
        }

        int sonuc = karsilastir(fiyat, ad, dugum);

        if (sonuc < 0) {
            dugum.sol = ekle(dugum.sol, ad, fiyat, miktar);
        } else {
            dugum.sag = ekle(dugum.sag, ad, fiyat, miktar);
        }

        yukseklikGuncelle(dugum);
        int denge = dengeFaktoru(dugum);

        // Sol-sol durumu: sağa dönüş yeterlidir.
        if (denge > 1 && karsilastir(fiyat, ad, dugum.sol) < 0) {
            return sagaDondur(dugum);
        }

        // Sağ-sağ durumu: sola dönüş yeterlidir.
        if (denge < -1 && karsilastir(fiyat, ad, dugum.sag) > 0) {
            return solaDondur(dugum);
        }

        // Sol-sağ durumu: önce sol çocuğu, sonra düğümü döndür.
        if (denge > 1 && karsilastir(fiyat, ad, dugum.sol) > 0) {
            dugum.sol = solaDondur(dugum.sol);
            return sagaDondur(dugum);
        }

        // Sağ-sol durumu: önce sağ çocuğu, sonra düğümü döndür.
        if (denge < -1 && karsilastir(fiyat, ad, dugum.sag) < 0) {
            dugum.sag = sagaDondur(dugum.sag);
            return solaDondur(dugum);
        }

        return dugum;
    }

    // Önce fiyatları, fiyatlar eşitse ürün adlarını karşılaştırır.
    private int karsilastir(double fiyat, String ad, UrunDugumu dugum) {
        int fiyatSonucu = Double.compare(fiyat, dugum.fiyat);

        if (fiyatSonucu != 0) {
            return fiyatSonucu;
        }

        return ad.compareToIgnoreCase(dugum.ad);
    }

    // Ürün adını bulmak için ağacı tarar.
    private UrunDugumu adaGoreAra(UrunDugumu dugum, String ad) {
        if (dugum == null) {
            return null;
        }

        if (dugum.ad.equalsIgnoreCase(ad)) {
            return dugum;
        }

        UrunDugumu bulunan = adaGoreAra(dugum.sol, ad);

        if (bulunan != null) {
            return bulunan;
        }

        return adaGoreAra(dugum.sag, ad);
    }

    // Ürün adına göre arama sonucunu dışarıya verir.
    public UrunBilgisi araAdaGore(String ad) {
        if (ad == null || ad.trim().isEmpty()) {
            return null;
        }

        UrunDugumu bulunan = adaGoreAra(kok, ad.trim());

        if (bulunan == null) {
            return null;
        }

        return new UrunBilgisi(bulunan.ad, bulunan.fiyat, bulunan.miktar);
    }

    // Ürünleri fiyata göre düşükten yükseğe yazdırır.
    public void fiyataGoreListele() {
        siraliListele(kok);
    }

    // Ürünleri fiyata göre düşükten yükseğe liste halinde döndürür.
    public List<UrunBilgisi> siraliListeAl() {
        List<UrunBilgisi> liste = new ArrayList<>();
        siraliListeTopla(kok, liste);
        return liste;
    }

    private void siraliListeTopla(UrunDugumu dugum, List<UrunBilgisi> liste) {
        if (dugum == null) return;
        siraliListeTopla(dugum.sol, liste);
        liste.add(new UrunBilgisi(dugum.ad, dugum.fiyat, dugum.miktar));
        siraliListeTopla(dugum.sag, liste);
    }

    // Belirtilen [minFiyat, maxFiyat] aralığındaki ürünleri AVL ağacında budamalı (pruning) olarak arar.
    public List<UrunBilgisi> fiyatAraligiAra(double minFiyat, double maxFiyat) {
        List<UrunBilgisi> sonuc = new ArrayList<>();
        fiyatAraligiTopla(kok, minFiyat, maxFiyat, sonuc);
        return sonuc;
    }

    private void fiyatAraligiTopla(UrunDugumu dugum, double minFiyat, double maxFiyat, List<UrunBilgisi> sonuc) {
        if (dugum == null) return;
        if (dugum.fiyat >= minFiyat) {
            fiyatAraligiTopla(dugum.sol, minFiyat, maxFiyat, sonuc);
        }
        if (dugum.fiyat >= minFiyat && dugum.fiyat <= maxFiyat) {
            sonuc.add(new UrunBilgisi(dugum.ad, dugum.fiyat, dugum.miktar));
        }
        if (dugum.fiyat <= maxFiyat) {
            fiyatAraligiTopla(dugum.sag, minFiyat, maxFiyat, sonuc);
        }
    }

    // Sol alt ağaç, düğüm, sağ alt ağaç sırasıyla dolaşır.
    private void siraliListele(UrunDugumu dugum) {
        if (dugum == null) {
            return;
        }

        siraliListele(dugum.sol);

        System.out.println(
                "Ürün: " + dugum.ad
                + " | Fiyat: " + dugum.fiyat
                + " | Stok miktarı: " + dugum.miktar
        );

        siraliListele(dugum.sag);
    }

    // Boş düğümün yüksekliği sıfırdır.
    private int yukseklik(UrunDugumu dugum) {
        if (dugum == null) {
            return 0;
        }

        return dugum.yukseklik;
    }

    // Düğümün yüksekliğini çocuklarının yüksekliklerine göre hesaplar.
    private void yukseklikGuncelle(UrunDugumu dugum) {
        dugum.yukseklik =
                1 + Math.max(yukseklik(dugum.sol), yukseklik(dugum.sag));
    }

    // Sol ve sağ alt ağaçların yükseklik farkını bulur.
    private int dengeFaktoru(UrunDugumu dugum) {
        if (dugum == null) {
            return 0;
        }

        return yukseklik(dugum.sol) - yukseklik(dugum.sag);
    }

    // Ağacı sağa döndürür.
    private UrunDugumu sagaDondur(UrunDugumu eskiKok) {
        UrunDugumu yeniKok = eskiKok.sol;
        UrunDugumu aktarilacak = yeniKok.sag;

        yeniKok.sag = eskiKok;
        eskiKok.sol = aktarilacak;

        yukseklikGuncelle(eskiKok);
        yukseklikGuncelle(yeniKok);

        return yeniKok;
    }

    // Ağacı sola döndürür.
    private UrunDugumu solaDondur(UrunDugumu eskiKok) {
        UrunDugumu yeniKok = eskiKok.sag;
        UrunDugumu aktarilacak = yeniKok.sol;

        yeniKok.sol = eskiKok;
        eskiKok.sag = aktarilacak;

        yukseklikGuncelle(eskiKok);
        yukseklikGuncelle(yeniKok);

        return yeniKok;
    }

    // Arama sonucundaki ürün bilgisini saklayıp dışarıya sunar.
    public static class UrunBilgisi {
        private final String ad;
        private final double fiyat;
        private final int miktar;

        public UrunBilgisi(String ad, double fiyat, int miktar) {
            this.ad = ad;
            this.fiyat = fiyat;
            this.miktar = miktar;
        }

        public String getAd() {
            return ad;
        }

        public double getFiyat() {
            return fiyat;
        }

        public int getMiktar() {
            return miktar;
        }
    }
}
