package test;

import arama.BST;
import model.Urun;

import java.util.List;

/**
 * arama.BST birim testleri (ekle, ara, araHepsi, alfabetik siraliListele ve aynı adlı ürünler).
 */
public class BSTTest {

    public static void main(String[] args) {
        calistir();
        System.out.println("[PASS] BSTTest tüm kontrolleri geçti.");
    }

    public static void calistir() {
        BST<Urun> bst = new BST<>();
        Urun u1 = new Urun(1, "Parol", "Ağrı Kesici", 40.0, 50, 10, 1);
        Urun u2 = new Urun(2, "Aspirin", "Ağrı Kesici", 30.0, 70, 10, 1);
        Urun u3 = new Urun(3, "Zyrtec", "Alerji", 90.0, 25, 10, 1);
        Urun u4 = new Urun(4, "Parol", "Ağrı Kesici", 55.0, 40, 10, 2); // Aynı ad, farklı ID!

        bst.ekle(u1.getAd(), u1);
        bst.ekle(u2.getAd(), u2);
        bst.ekle(u3.getAd(), u3);
        bst.ekle(u4.getAd(), u4);

        dogrula(bst.ara("aspirin") != null && bst.ara("aspirin").getId() == 2, "Büyük/küçük harf duyarsız arama çalışmalı");
        dogrula(bst.ara("Olmayan") == null, "Olmayan ürün null dönmeli");

        List<Urun> parollar = bst.araHepsi("Parol");
        dogrula(parollar.size() == 2, "Aynı ada sahip iki farklı ürünün ikisi de araHepsi() ile dönmeli");

        List<Urun> sirali = bst.siraliListele();
        dogrula(sirali.size() == 4, "siraliListele() 4 ürünü de kaybetmeden döndürmeli");
        dogrula("Aspirin".equals(sirali.get(0).getAd()), "Alfabetik ilk ürün Aspirin olmalı");
        dogrula("Zyrtec".equals(sirali.get(3).getAd()), "Alfabetik son ürün Zyrtec olmalı");
    }

    private static void dogrula(boolean kosul, String mesaj) {
        if (!kosul) {
            throw new AssertionError("BSTTest HATA: " + mesaj);
        }
    }
}
