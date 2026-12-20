package test;

import islem.Heap;
import model.Urun;

import java.util.List;

/**
 * islem.Heap (Min-Heap) birim testleri.
 */
public class HeapTest {

    public static void main(String[] args) {
        calistir();
        System.out.println("[PASS] HeapTest tüm kontrolleri geçti.");
    }

    public static void calistir() {
        Heap heap = new Heap(4); // kapasite artışını da test et
        dogrula(heap.isEmpty() && heap.boyut() == 0, "Yeni heap boş olmalı");
        dogrula(heap.peek() == null && heap.enKucukCikar() == null, "Boş heap null dönmeli");

        int[] stoklar = {50, 12, 85, 5, 30, 19, 1, 42};
        for (int i = 0; i < stoklar.length; i++) {
            heap.ekle(new Urun(i + 1, "Ilac-" + i, "Genel", 25.0, stoklar[i], 15, 1));
        }

        dogrula(heap.boyut() == stoklar.length, "Boyut 8 olmalı");
        dogrula(heap.peek().getAdet() == 1, "Kökte en küçük stok (1) olmalı");

        // siraliKopyaAl heap'i bozmadan artan sıra vermeli
        List<Urun> kopya = heap.siraliKopyaAl();
        dogrula(kopya.size() == stoklar.length, "siraliKopyaAl tüm elemanları içermeli");
        dogrula(heap.boyut() == stoklar.length, "siraliKopyaAl orijinal heap boyutunu değiştirmemeli");
        for (int i = 1; i < kopya.size(); i++) {
            dogrula(kopya.get(i - 1).getAdet() <= kopya.get(i).getAdet(), "Kopya artan stok sırasıyla olmalı");
        }

        // Tek tek çıkarma sırası
        int onceki = -1;
        while (!heap.isEmpty()) {
            Urun cikan = heap.enKucukCikar();
            dogrula(cikan.getAdet() >= onceki, "enKucukCikar küçükten büyüğe dönmeli");
            onceki = cikan.getAdet();
        }
        dogrula(heap.isEmpty(), "Tüm elemanlar çıkınca heap boş olmalı");
    }

    private static void dogrula(boolean kosul, String mesaj) {
        if (!kosul) {
            throw new AssertionError("HeapTest HATA: " + mesaj);
        }
    }
}
