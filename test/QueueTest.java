package test;

import islem.Queue;
import model.StokHareketi;

import java.util.List;

/**
 * islem.Queue (FIFO) birim testleri.
 */
public class QueueTest {

    public static void main(String[] args) {
        calistir();
        System.out.println("[PASS] QueueTest tüm kontrolleri geçti.");
    }

    public static void calistir() {
        Queue<StokHareketi> kuyruk = new Queue<>();
        dogrula(kuyruk.isEmpty() && kuyruk.boyut() == 0, "Yeni kuyruk boş olmalı");
        dogrula(kuyruk.peek() == null, "Boş kuyrukta peek null dönmeli");

        boolean istisnaAldi = false;
        try {
            kuyruk.dequeue();
        } catch (RuntimeException e) {
            istisnaAldi = true;
        }
        dogrula(istisnaAldi, "Boş kuyruktan dequeue RuntimeException fırlatmalı");

        StokHareketi s1 = new StokHareketi(1, StokHareketi.TUR_CIKIS, 15, 1, 1);
        StokHareketi s2 = new StokHareketi(2, StokHareketi.TUR_CIKIS, 30, 2, 2);
        StokHareketi s3 = new StokHareketi(3, StokHareketi.TUR_TRANSFER, 10, 1, 3);

        kuyruk.enqueue(s1);
        kuyruk.enqueue(s2);
        kuyruk.enqueue(s3);

        dogrula(kuyruk.boyut() == 3, "3 sipariş eklendiğinde boyut 3 olmalı");
        dogrula(kuyruk.peek() == s1, "peek() ilk eklenen s1'i göstermeli");

        List<StokHareketi> liste = kuyruk.hepsiniListele();
        dogrula(liste.size() == 3 && liste.get(0) == s1 && liste.get(2) == s3, "hepsiniListele() FIFO sırasını korumalı");

        // FIFO sırası doğrulaması
        dogrula(kuyruk.dequeue() == s1, "İlk dequeue s1 dönmeli");
        dogrula(kuyruk.dequeue() == s2, "İkinci dequeue s2 dönmeli");
        dogrula(kuyruk.dequeue() == s3, "Üçüncü dequeue s3 dönmeli");
        dogrula(kuyruk.isEmpty() && kuyruk.boyut() == 0, "Kuyruk boşalmalı");
    }

    private static void dogrula(boolean kosul, String mesaj) {
        if (!kosul) {
            throw new AssertionError("QueueTest HATA: " + mesaj);
        }
    }
}
