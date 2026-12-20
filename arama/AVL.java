package arama;

import java.util.ArrayList;
import java.util.List;

// Urunleri fiyata gore tutan AVL agaci
public class AVL {

    // Menu.java'nin kullandigi ic sinif
    public static class UrunBilgisi {
        private String ad;
        private double fiyat;
        private int adet;

        public UrunBilgisi(String ad, double fiyat, int adet) {
            this.ad = ad;
            this.fiyat = fiyat;
            this.adet = adet;
        }

        public String getAd() { return ad; }
        public double getFiyat() { return fiyat; }
        public int getAdet() { return adet; }
    }

    private class Node {
        UrunBilgisi veri;
        Node sol, sag;
        int yukseklik;

        Node(UrunBilgisi veri) {
            this.veri = veri;
            this.yukseklik = 1;
        }
    }

    private Node kok;

    private int yukseklik(Node n) {
        return n == null ? 0 : n.yukseklik;
    }

    private int denge(Node n) {
        return n == null ? 0 : yukseklik(n.sol) - yukseklik(n.sag);
    }

    private Node sagaDondur(Node y) {
        Node x = y.sol;
        Node t2 = x.sag;

        x.sag = y;
        y.sol = t2;

        y.yukseklik = Math.max(yukseklik(y.sol), yukseklik(y.sag)) + 1;
        x.yukseklik = Math.max(yukseklik(x.sol), yukseklik(x.sag)) + 1;
        return x;
    }

    private Node solaDondur(Node x) {
        Node y = x.sag;
        Node t2 = y.sol;

        y.sol = x;
        x.sag = t2;

        x.yukseklik = Math.max(yukseklik(x.sol), yukseklik(x.sag)) + 1;
        y.yukseklik = Math.max(yukseklik(y.sol), yukseklik(y.sag)) + 1;
        return y;
    }

    public void ekleFiyatla(String ad, double fiyat, int adet) {
        if (ad == null || ad.trim().isEmpty()) {
            throw new IllegalArgumentException("Urun adi bos olamaz");
        }
        kok = ekleRec(kok, new UrunBilgisi(ad, fiyat, adet));
    }

    private Node ekleRec(Node n, UrunBilgisi veri) {
        if (n == null) return new Node(veri);

        if (veri.getFiyat() < n.veri.getFiyat() ||
                (veri.getFiyat() == n.veri.getFiyat() && veri.getAd().compareToIgnoreCase(n.veri.getAd()) < 0)) {
            n.sol = ekleRec(n.sol, veri);
        } else {
            n.sag = ekleRec(n.sag, veri);
        }

        n.yukseklik = 1 + Math.max(yukseklik(n.sol), yukseklik(n.sag));
        int d = denge(n);

        // LL
        if (d > 1 && veri.getFiyat() < n.sol.veri.getFiyat()) return sagaDondur(n);
        // RR
        if (d < -1 && veri.getFiyat() > n.sag.veri.getFiyat()) return solaDondur(n);
        // LR
        if (d > 1 && veri.getFiyat() > n.sol.veri.getFiyat()) {
            n.sol = solaDondur(n.sol);
            return sagaDondur(n);
        }
        // RL
        if (d < -1 && veri.getFiyat() < n.sag.veri.getFiyat()) {
            n.sag = sagaDondur(n.sag);
            return solaDondur(n);
        }

        return n;
    }

    // Menu.java'nin cagirdigi fiyat araligi sorgusu
    public List<UrunBilgisi> fiyatAraligiAra(double min, double max) {
        List<UrunBilgisi> sonuc = new ArrayList<>();
        aralikRec(kok, min, max, sonuc);
        return sonuc;
    }

    private void aralikRec(Node n, double min, double max, List<UrunBilgisi> sonuc) {
        if (n == null) return;
        if (n.veri.getFiyat() > min) aralikRec(n.sol, min, max, sonuc);
        if (n.veri.getFiyat() >= min && n.veri.getFiyat() <= max) sonuc.add(n.veri);
        if (n.veri.getFiyat() < max) aralikRec(n.sag, min, max, sonuc);
    }
}
