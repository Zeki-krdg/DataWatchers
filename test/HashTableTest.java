package test;

import model.Urun;
import veri.HashTable;

import java.util.List;

/**
 * veri.HashTable birim testleri (ekle, bul, sil, çakışma zincirleme ve otomatik rehash).
 */
public class HashTableTest {

    public static void main(String[] args) {
        calistir();
        System.out.println("[PASS] HashTableTest tüm kontrolleri geçti.");
    }

    public static void calistir() {
        HashTable tablo = new HashTable();
        dogrula(tablo.bosmu(), "Yeni tablo boş olmalı");
        dogrula(tablo.boyut() == 0, "Başlangıç boyutu 0 olmalı");

        // Temel ekleme ve O(1) arama
        Urun u1 = new Urun(1, "Parol", "Ağrı Kesici", 45.0, 100, 20, 1);
        Urun u2 = new Urun(18, "Aspirin", "Ağrı Kesici", 35.0, 80, 15, 1); // 1 % 17 == 18 % 17 (çakışma!)
        tablo.ekle(u1.getId(), u1);
        tablo.ekle(u2.getId(), u2);

        dogrula(tablo.boyut() == 2, "Çakışan iki ürün eklendiğinde boyut 2 olmalı");
        dogrula("Parol".equals(tablo.bul(1).getAd()), "ID 1 bulunmalı");
        dogrula("Aspirin".equals(tablo.bul(18).getAd()), "Aynı slotta zincirlenen ID 18 bulunmalı");
        dogrula(tablo.icerir(18), "icerir(18) true dönmeli");
        dogrula(tablo.bul(999) == null, "Olmayan ID null dönmeli");

        // Aynı anahtar güncelleme (boyut artmamalı)
        Urun u1Guncel = new Urun(1, "Parol 500mg", "Ağrı Kesici", 52.5, 120, 20, 1);
        tablo.ekle(1, u1Guncel);
        dogrula(tablo.boyut() == 2, "Güncellemede boyut artmamalı");
        dogrula("Parol 500mg".equals(tablo.bul(1).getAd()), "Güncel ad dönmeli");

        // Silme (zincir koparmadan)
        Urun silinen = tablo.sil(18);
        dogrula(silinen != null && silinen.getId() == 18, "Silinen ürün 18 olmalı");
        dogrula(tablo.bul(18) == null, "Silinen ürün artık bulunmamalı");
        dogrula(tablo.bul(1) != null, "Aynı slottaki diğer ürün (1) korunmalı");
        dogrula(tablo.boyut() == 1, "Silme sonrası boyut 1 olmalı");

        // Rehash testi (yük faktörü 0.75 aşımı: 17 * 0.75 = 12.75 -> 40 ürün ekle)
        for (int i = 100; i < 140; i++) {
            tablo.ekle(i, new Urun(i, "Ilac-" + i, "Genel", 10.0 + i, i, 10, 1));
        }
        dogrula(tablo.boyut() == 41, "Rehash sonrası 41 ürün olmalı");
        for (int i = 100; i < 140; i++) {
            dogrula(tablo.bul(i) != null, "Rehash sonrası ID " + i + " kaybolmamalı");
        }
        List<Urun> tum = tablo.hepsiniAl();
        dogrula(tum.size() == 41, "hepsiniAl() 41 ürün dönmeli");

        tablo.temizle();
        dogrula(tablo.bosmu() && tablo.boyut() == 0, "temizle() sonrası tablo boş olmalı");
    }

    private static void dogrula(boolean kosul, String mesaj) {
        if (!kosul) {
            throw new AssertionError("HashTableTest HATA: " + mesaj);
        }
    }
}
