package arama;

import model.Urun;

// Merge Sort (fiyata gore artan siralar)
public class Siralama {

    // Menu.java'nin cagirdigi metot: Siralama.sirala(dizi)
    public static void sirala(Urun[] dizi) {
        if (dizi == null || dizi.length <= 1) return;
        mergeSort(dizi, 0, dizi.length - 1);
    }

    private static void mergeSort(Urun[] dizi, int sol, int sag) {
        if (sol < sag) {
            int orta = (sol + sag) / 2;
            mergeSort(dizi, sol, orta);
            mergeSort(dizi, orta + 1, sag);
            birlestir(dizi, sol, orta, sag);
        }
    }

    private static void birlestir(Urun[] dizi, int sol, int orta, int sag) {
        int n1 = orta - sol + 1;
        int n2 = sag - orta;

        Urun[] solDizi = new Urun[n1];
        Urun[] sagDizi = new Urun[n2];

        for (int i = 0; i < n1; i++) solDizi[i] = dizi[sol + i];
        for (int j = 0; j < n2; j++) sagDizi[j] = dizi[orta + 1 + j];

        int i = 0, j = 0, k = sol;
        while (i < n1 && j < n2) {
            if (solDizi[i].getFiyat() <= sagDizi[j].getFiyat()) {
                dizi[k++] = solDizi[i++];
            } else {
                dizi[k++] = sagDizi[j++];
            }
        }

        while (i < n1) dizi[k++] = solDizi[i++];
        while (j < n2) dizi[k++] = sagDizi[j++];
    }
}
