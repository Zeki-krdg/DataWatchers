package test;

import depo.Graf;

import java.util.List;

/**
 * depo.Graf ve BFS en kısa rota birim testleri.
 */
public class GrafTest {

    public static void main(String[] args) {
        calistir();
        System.out.println("[PASS] GrafTest tüm kontrolleri geçti.");
    }

    public static void calistir() {
        // 6 depolu çoklu bağlantılı ağ (kısayol rotalarıyla)
        Graf g = new Graf(6);
        g.yolEkle(0, 1);
        g.yolEkle(1, 2);
        g.yolEkle(2, 3);
        g.yolEkle(3, 4);
        g.yolEkle(4, 5);
        g.yolEkle(0, 2); // kısayol
        g.yolEkle(2, 5); // kısayol

        dogrula(g.enKisaYolBFS(0, 0) == 0, "Aynı depoya adım sayısı 0 olmalı");
        dogrula(g.enKisaYolBFS(0, 5) == 2, "0 -> 2 -> 5 kısayolu 2 aktarmada bulunmalı");

        List<Integer> rota = g.enKisaRotaBFS(0, 5);
        dogrula(rota.size() == 3 && rota.get(0) == 0 && rota.get(1) == 2 && rota.get(2) == 5,
                "enKisaRotaBFS [0, 2, 5] rotasını dönmeli");

        // Bağlantısız graf testi
        Graf kopuk = new Graf(3);
        kopuk.yolEkle(0, 1);
        dogrula(kopuk.enKisaYolBFS(0, 2) == -1, "Yol yoksa -1 dönmeli");
        dogrula(kopuk.enKisaRotaBFS(0, 2).isEmpty(), "Yol yoksa boş rota listesi dönmeli");
    }

    private static void dogrula(boolean kosul, String mesaj) {
        if (!kosul) {
            throw new AssertionError("GrafTest HATA: " + mesaj);
        }
    }
}
