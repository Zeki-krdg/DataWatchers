package test;

import arama.AVL;
import arama.Siralama;
import depo.DepoYonetimi;
import model.Depo;
import model.Kullanici;
import model.Urun;

import java.util.List;

/**
 * AVL dengeli ağacı, Merge Sort (Siralama), DepoYonetimi (Bağlı Liste),
 * Urun.transferEt ve Kullanici şifreleme doğrulama testleri.
 */
public class AVLVeSistemTest {

    public static void main(String[] args) {
        calistir();
        System.out.println("[PASS] AVLVeSistemTest tüm kontrolleri geçti.");
    }

    public static void calistir() {
        // 1. AVL rotasyon & fiyat aralığı testi (aynı adlı farklı fiyatlı ürünler dahil)
        AVL avl = new AVL();
        avl.ekleFiyatla("IlacA", 500.0, 10);
        avl.ekleFiyatla("IlacB", 100.0, 20);
        avl.ekleFiyatla("IlacC", 300.0, 15);
        avl.ekleFiyatla("IlacA", 200.0, 30); // Aynı ad, farklı fiyat
        avl.ekleFiyatla("IlacD", 800.0, 5);

        List<AVL.UrunBilgisi> aralik = avl.fiyatAraligiAra(150.0, 550.0);
        dogrula(aralik.size() == 3, "AVL [150, 550] aralığında 3 kayıt dönmeli (200, 300, 500)");
        dogrula(aralik.get(0).getFiyat() == 200.0 && aralik.get(2).getFiyat() == 500.0,
                "AVL sonuçları fiyata göre artan sırada olmalı");

        // 2. Merge Sort (arama.Siralama) testi
        Urun[] dizi = {
                new Urun(1, "A", "K", 450.0, 10, 2, 1),
                new Urun(2, "B", "K", 120.0, 10, 2, 1),
                new Urun(3, "C", "K", 980.0, 10, 2, 1),
                new Urun(4, "D", "K", 120.0, 10, 2, 1),
                new Urun(5, "E", "K", 310.0, 10, 2, 1)
        };
        Siralama.sirala(dizi);
        for (int i = 1; i < dizi.length; i++) {
            dogrula(dizi[i - 1].getFiyat() <= dizi[i].getFiyat(), "Merge Sort artan fiyat sırası vermeli");
        }
        dogrula(dizi[0].getId() == 2 && dizi[1].getId() == 4, "Merge Sort eşit fiyatlarda kararlı (stable) kalmalı");

        // 3. Urun.transferEt atomik çoklu depo transfer testi
        Urun t = new Urun(10, "Parol", "Genel", 50.0, 100, 10, 1);
        t.transferEt(1, 2, 40);
        dogrula(t.getDepoAdedi(1) == 60 && t.getDepoAdedi(2) == 40 && t.getAdet() == 100,
                "Kısmi transfer kaynak/hedef/toplam stoğu korumalı");
        t.transferEt(1, 2, 60);
        dogrula(t.getDepoAdedi(1) == 0 && t.getDepoAdedi(2) == 100 && t.getDepoId() == 2,
                "Tam transfer sonrası ana depoId hedefe güncellenmeli");

        // 4. DepoYonetimi bağlı liste & kapasite testi
        DepoYonetimi dy = new DepoYonetimi();
        dy.depoEkle(new Depo(1, "Merkez", 100, "Istanbul"));
        dogrula(dy.ilacEkle(new Urun(1, "X", "K", 10, 60, 5, 1), 100), "Kapasite içi ekleme başarılı olmalı");
        dogrula(!dy.ilacEkle(new Urun(2, "Y", "K", 10, 50, 5, 1), 100), "Kapasite aşımında false dönmeli");
        dogrula(dy.depoSil(1), "Depo silme true dönmeli");

        // 5. Kullanici TC & tuzlanmış SHA-256 doğrulama
        dogrula(Kullanici.tcGecerliMi("10101010110"), "Geçerli TC kabul edilmeli");
        dogrula(Kullanici.tcGecerliMi("12345678908"), "Çift sayı ile biten TC kabul edilmeli");
        dogrula(!Kullanici.tcGecerliMi("01234567890"), "0 ile başlayan TC reddedilmeli");
        dogrula(!Kullanici.tcGecerliMi("12345678901"), "Tek sayı ile biten TC reddedilmeli");
        dogrula(!Kullanici.tcGecerliMi("11111111113"), "Tek sayı (3) ile biten TC reddedilmeli");
        Kullanici k = Kullanici.yeniOlustur("10101010110", "Test Kullanici", "gizli123");
        dogrula(k.sifreDogrula("gizli123"), "Doğru şifre onaylanmalı");
        dogrula(!k.sifreDogrula("yanlis"), "Yanlış şifre reddedilmeli");
    }

    private static void dogrula(boolean kosul, String mesaj) {
        if (!kosul) {
            throw new AssertionError("AVLVeSistemTest HATA: " + mesaj);
        }
    }
}
