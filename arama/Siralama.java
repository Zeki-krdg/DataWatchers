package arama;
import model.Urun;
public class Siralama {

    public static void sirala(Urun[] urunler) {
        if (urunler == null || urunler.length < 2) {
            return;
        }

        Urun[] gecici = new Urun[urunler.length];
        sirala(urunler, gecici, 0, urunler.length - 1);
    }

    private static void sirala(
            Urun[] urunler, Urun[] gecici, int sol, int sag) {

        if (sol >= sag) {
            return;
        }

        int orta = sol + (sag - sol) / 2;

        sirala(urunler, gecici, sol, orta);
        sirala(urunler, gecici, orta + 1, sag);

        birlestir(urunler, gecici, sol, orta, sag);
    }

    private static void birlestir(
            Urun[] urunler, Urun[] gecici,
            int sol, int orta, int sag) {

        int i = sol;
        int j = orta + 1;
        int k = sol;

        while (i <= orta && j <= sag) {
            
            if (urunler[i].getFiyat() <= urunler[j].getFiyat()) {
                gecici[k++] = urunler[i++];
            } else {
                gecici[k++] = urunler[j++];
            }
        }

        while (i <= orta) {
            gecici[k++] = urunler[i++];
        }

        while (j <= sag) {
            gecici[k++] = urunler[j++];
        }

        for (int x = sol; x <= sag; x++) {
            urunler[x] = gecici[x];
        }
    }
}
