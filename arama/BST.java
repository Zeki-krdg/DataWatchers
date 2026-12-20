package arama;

import java.util.ArrayList;
import java.util.List;

public class BST<T> {

    private class Dugum {
        String ad;
        T urun;
        Dugum sol;
        Dugum sag;

        Dugum(String ad, T urun) {
            this.ad = ad;
            this.urun = urun;
        }
    }

    private Dugum kok;

    // Ürünü adına göre ağaca ekler.
    public void ekle(String ad, T urun) {
        kok = ekle(kok, ad, urun);
    }

    private Dugum ekle(Dugum dugum, String ad, T urun) {
        if (dugum == null) {
            return new Dugum(ad, urun);
        }

        int sonuc = ad.compareToIgnoreCase(dugum.ad);

        if (sonuc < 0) {
            dugum.sol = ekle(dugum.sol, ad, urun);
        } else if (sonuc > 0) {
            dugum.sag = ekle(dugum.sag, ad, urun);
        } else if (dugum.urun != null && dugum.urun.equals(urun)) {
            // Aynı ürün güncellenirse düğümdeki referansı yenile.
            dugum.urun = urun;
        } else {
            // Aynı ada sahip farklı ID'li ürün kaybolmasın diye sağ alt ağaca eklenir.
            dugum.sag = ekle(dugum.sag, ad, urun);
        }

        return dugum;
    }

    // Ürün adına göre arar. Bulamazsa null döndürür.
    public T ara(String ad) {
        Dugum dugum = kok;

        while (dugum != null) {
            int sonuc = ad.compareToIgnoreCase(dugum.ad);

            if (sonuc == 0) {
                return dugum.urun;
            } else if (sonuc < 0) {
                dugum = dugum.sol;
            } else {
                dugum = dugum.sag;
            }
        }

        return null;
    }

    // Aynı ada sahip tüm ürünleri liste halinde döndürür.
    public List<T> araHepsi(String ad) {
        List<T> sonuclar = new ArrayList<>();
        araHepsi(kok, ad, sonuclar);
        return sonuclar;
    }

    private void araHepsi(Dugum dugum, String ad, List<T> sonuclar) {
        if (dugum == null || ad == null) {
            return;
        }
        int sonuc = ad.compareToIgnoreCase(dugum.ad);
        if (sonuc < 0) {
            araHepsi(dugum.sol, ad, sonuclar);
        } else if (sonuc > 0) {
            araHepsi(dugum.sag, ad, sonuclar);
        } else {
            sonuclar.add(dugum.urun);
            araHepsi(dugum.sag, ad, sonuclar);
        }
    }

    // Ürünleri ada göre sıralı liste halinde verir.
    public List<T> siraliListele() {
        List<T> liste = new ArrayList<>();
        siraliListele(kok, liste);
        return liste;
    }

    private void siraliListele(Dugum dugum, List<T> liste) {
        if (dugum != null) {
            siraliListele(dugum.sol, liste);
            liste.add(dugum.urun);
            siraliListele(dugum.sag, liste);
        }
    }
}
