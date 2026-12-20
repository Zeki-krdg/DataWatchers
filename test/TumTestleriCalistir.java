package test;

/**
 * Tüm birim testlerini tek seferde çalıştıran ana test koşucu.
 * Çalıştırma: java -cp out test.TumTestleriCalistir
 */
public class TumTestleriCalistir {

    public static void main(String[] args) {
        System.out.println("=== EczaDepo Pro / DataWatchers Birim Testleri Başlatılıyor ===");
        HashTableTest.calistir();
        System.out.println("  [OK] HashTableTest");
        StackTest.calistir();
        System.out.println("  [OK] StackTest");
        QueueTest.calistir();
        System.out.println("  [OK] QueueTest");
        HeapTest.calistir();
        System.out.println("  [OK] HeapTest");
        BSTTest.calistir();
        System.out.println("  [OK] BSTTest");
        GrafTest.calistir();
        System.out.println("  [OK] GrafTest");
        AVLVeSistemTest.calistir();
        System.out.println("  [OK] AVLVeSistemTest");
        System.out.println("=== TÜM 7 TEST PAKETİ BAŞARIYLA GEÇTİ ===");
    }
}
