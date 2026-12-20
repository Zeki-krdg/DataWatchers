package islem;

import model.Urun;
import java.util.ArrayList;
import java.util.List;

/**
 * Kritik stok önceliklendirme için Min-Heap veri yapısı.
 * Stok adedi en düşük olan ürünü her zaman kökte (O(1)) tutar.
 */
public class Heap {
    private Urun[] dizi;
    private int boyut;

    public Heap() {
        this(32);
    }

    public Heap(int baslangicKapasite) {
        if (baslangicKapasite <= 0) {
            throw new IllegalArgumentException("Kapasite pozitif olmalıdır.");
        }
        this.dizi = new Urun[baslangicKapasite];
        this.boyut = 0;
    }

    public void ekle(Urun urun) {
        if (urun == null) {
            throw new IllegalArgumentException("Ürün null olamaz.");
        }
        if (boyut == dizi.length) {
            kapasiteArtir();
        }
        dizi[boyut] = urun;
        yukariTasi(boyut);
        boyut++;
    }

    public Urun peek() {
        return boyut == 0 ? null : dizi[0];
    }

    public Urun enKucukCikar() {
        if (boyut == 0) {
            return null;
        }
        Urun enKucuk = dizi[0];
        boyut--;
        dizi[0] = dizi[boyut];
        dizi[boyut] = null;
        if (boyut > 0) {
            asagiTasi(0);
        }
        return enKucuk;
    }

    public boolean isEmpty() {
        return boyut == 0;
    }

    public int boyut() {
        return boyut;
    }

    /**
     * Heap'i bozmadan tüm ürünleri en düşük stoktan en yüksek stoka sıralı döndürür.
     */
    public List<Urun> siraliKopyaAl() {
        Heap kopya = new Heap(Math.max(1, boyut));
        for (int i = 0; i < boyut; i++) {
            kopya.ekle(dizi[i]);
        }
        List<Urun> sonuc = new ArrayList<>(boyut);
        while (!kopya.isEmpty()) {
            sonuc.add(kopya.enKucukCikar());
        }
        return sonuc;
    }

    private void yukariTasi(int index) {
        while (index > 0) {
            int ebeveyn = (index - 1) / 2;
            if (dizi[index].getAdet() < dizi[ebeveyn].getAdet()) {
                takas(index, ebeveyn);
                index = ebeveyn;
            } else {
                break;
            }
        }
    }

    private void asagiTasi(int index) {
        while (true) {
            int sol = 2 * index + 1;
            int sag = 2 * index + 2;
            int enKucuk = index;

            if (sol < boyut && dizi[sol].getAdet() < dizi[enKucuk].getAdet()) {
                enKucuk = sol;
            }
            if (sag < boyut && dizi[sag].getAdet() < dizi[enKucuk].getAdet()) {
                enKucuk = sag;
            }
            if (enKucuk != index) {
                takas(index, enKucuk);
                index = enKucuk;
            } else {
                break;
            }
        }
    }

    private void takas(int i, int j) {
        Urun gecici = dizi[i];
        dizi[i] = dizi[j];
        dizi[j] = gecici;
    }

    private void kapasiteArtir() {
        Urun[] yeniDizi = new Urun[dizi.length * 2];
        System.arraycopy(dizi, 0, yeniDizi, 0, dizi.length);
        dizi = yeniDizi;
    }
}
