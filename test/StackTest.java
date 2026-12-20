package test;

import islem.Stack;
import model.StokHareketi;

/**
 * islem.Stack (LIFO) birim testleri.
 */
public class StackTest {

    public static void main(String[] args) {
        calistir();
        System.out.println("[PASS] StackTest tüm kontrolleri geçti.");
    }

    public static void calistir() {
        Stack<StokHareketi> yigin = new Stack<>();
        dogrula(yigin.isEmpty(), "Yeni yığın boş olmalı");
        dogrula(yigin.boyut() == 0, "Başlangıç boyutu 0 olmalı");
        dogrula(yigin.peek() == null && yigin.pop() == null, "Boş yığında peek/pop null dönmeli");

        StokHareketi h1 = new StokHareketi(1, StokHareketi.TUR_GIRIS, 50, 1, 1);
        StokHareketi h2 = new StokHareketi(1, StokHareketi.TUR_TRANSFER, 20, 1, 2);
        StokHareketi h3 = new StokHareketi(2, StokHareketi.TUR_CIKIS, 10, 2, 2);

        yigin.push(h1);
        yigin.push(h2);
        yigin.push(h3);

        dogrula(!yigin.isEmpty() && yigin.boyut() == 3, "3 eleman sonrası boyut 3 olmalı");
        dogrula(yigin.peek() == h3, "peek() en son eklenen h3'ü göstermeli");

        // LIFO sırası doğrulaması
        dogrula(yigin.pop() == h3, "İlk pop h3 dönmeli");
        dogrula(yigin.pop() == h2, "İkinci pop h2 dönmeli");
        dogrula(yigin.boyut() == 1, "Kalan boyut 1 olmalı");
        dogrula(yigin.pop() == h1, "Son pop h1 dönmeli");
        dogrula(yigin.isEmpty() && yigin.boyut() == 0, "Tüm elemanlar çıkınca yığın boş olmalı");
    }

    private static void dogrula(boolean kosul, String mesaj) {
        if (!kosul) {
            throw new AssertionError("StackTest HATA: " + mesaj);
        }
    }
}
