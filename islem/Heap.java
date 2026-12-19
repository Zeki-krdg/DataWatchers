package islem;

import java.util.Comparator;


public class Heap<T> {

    private Object[] dizi;
    private int boyut;
    private final Comparator<T> karsilastirici;

    public Heap(Comparator<T> karsilastirici) {
        this(karsilastirici, 16);
    }

    public Heap(Comparator<T> karsilastirici, int baslangicKapasite) {
        if (karsilastirici == null) {
            throw new IllegalArgumentException("Karşılaştırıcı boş olamaz.");
        }
        this.karsilastirici = karsilastirici;
        this.dizi = new Object[Math.max(baslangicKapasite, 2)];
    }

    public void add(T eleman) {
        if (boyut == dizi.length) {
            kapasiteyiBuyut();
        }
        dizi[boyut] = eleman;
        yukariTasi(boyut);
        boyut++;
    }

    public T peek() {
        if (isEmpty()) {
            throw new IllegalStateException("Heap boş.");
        }
        return get(0);
    }

    public T poll() {
        if (isEmpty()) {
            throw new IllegalStateException("Heap boş.");
        }
        T kok = get(0);
        boyut--;
        dizi[0] = dizi[boyut];
        dizi[boyut] = null;
        if (boyut > 0) {
            asagiTasi(0);
        }
        return kok;
    }

   
    public void buildHeap(T[] elemanlar) {
        dizi = new Object[Math.max(elemanlar.length, 2)];
        boyut = elemanlar.length;
        for (int i = 0; i < boyut; i++) {
            dizi[i] = elemanlar[i];
        }
        for (int i = boyut / 2 - 1; i >= 0; i--) {
            asagiTasi(i);
        }
    }

    public boolean isEmpty() {
        return boyut == 0;
    }

    public int size() {
        return boyut;
    }

    public void clear() {
        dizi = new Object[16];
        boyut = 0;
    }

    
    @SuppressWarnings("unchecked")
    private T get(int i) {
        return (T) dizi[i];
    }

    private void yukariTasi(int i) {
        while (i > 0) {
            int ebeveyn = (i - 1) / 2;
            if (karsilastirici.compare(get(i), get(ebeveyn)) >= 0) {
                break;
            }
            takas(i, ebeveyn);
            i = ebeveyn;
        }
    }

    private void asagiTasi(int i) {
        while (true) {
            int sol = 2 * i + 1;
            int sag = sol + 1;
            int en = i;
            if (sol < boyut && karsilastirici.compare(get(sol), get(en)) < 0) {
                en = sol;
            }
            if (sag < boyut && karsilastirici.compare(get(sag), get(en)) < 0) {
                en = sag;
            }
            if (en == i) {
                break;
            }
            takas(i, en);
            i = en;
        }
    }

    private void takas(int a, int b) {
        Object gecici = dizi[a];
        dizi[a] = dizi[b];
        dizi[b] = gecici;
    }

    private void kapasiteyiBuyut() {
        Object[] yeni = new Object[dizi.length * 2];
        for (int i = 0; i < boyut; i++) {
            yeni[i] = dizi[i];
        }
        dizi = yeni;
    }
}
