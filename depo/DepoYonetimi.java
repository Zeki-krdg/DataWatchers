package depo;

import model.Depo;
import model.Urun;
import java.util.ArrayList;
import java.util.List;

// Urun bagli liste dugumu
class IlacDugum {
    Urun urun;
    IlacDugum sonraki;

    public IlacDugum(Urun urun) {
        this.urun = urun;
        this.sonraki = null;
    }
}

public class DepoYonetimi {
    private List<Depo> depoListesi = new ArrayList<>();
    private IlacDugum bas = null;
    private int toplamMiktar = 0;

    // Depo ekleme
    public void depoEkle(Depo d) {
        depoListesi.add(d);
    }

    // Depo silme
    public boolean depoSil(int id) {
        for (int i = 0; i < depoListesi.size(); i++) {
            if (depoListesi.get(i).getId() == id) {
                depoListesi.remove(i);
                return true;
            }
        }
        return false;
    }

    // Depoya bagli liste ile urun ekleme
    public boolean ilacEkle(Urun yeni, int maxKapasite) {
        if (toplamMiktar + yeni.getAdet() > maxKapasite) {
            System.out.println("Kapasite yetersiz, urun eklenemedi.");
            return false;
        }

        IlacDugum yeniDugum = new IlacDugum(yeni);
        yeniDugum.sonraki = bas;
        bas = yeniDugum;
        toplamMiktar += yeni.getAdet();
        return true;
    }

    // Bagli listedeki urunleri ekrana basma
    public void ilaclariGoster() {
        if (bas == null) {
            System.out.println("Depoda urun yok.");
            return;
        }

        IlacDugum temp = bas;
        while (temp != null) {
            System.out.println(
                    "ID: " + temp.urun.getId() + " - Ad: " + temp.urun.getAd() + " - Miktar: " + temp.urun.getAdet());
            temp = temp.sonraki;
        }
    }
}