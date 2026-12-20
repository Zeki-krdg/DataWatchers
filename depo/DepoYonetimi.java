package depo;

import model.Depo;
import model.Urun;
import java.util.ArrayList;
import java.util.List;

class IlacDugum {
    Urun urun;
    IlacDugum sonraki;

    public IlacDugum(Urun urun) {
        this.urun = urun;
        this.sonraki = null;
    }
}

public class DepoYonetimi {
    private List<Depo> depolar = new ArrayList<>();
    private IlacDugum bas = null;
    private int toplamAdet = 0;

    public void depoEkle(Depo d) {
        depolar.add(d);
    }

    public boolean depoSil(int id) {
        for (int i = 0; i < depolar.size(); i++) {
            if (depolar.get(i).getId() == id) {
                depolar.remove(i);
                return true;
            }
        }
        return false;
    }

    public boolean ilacEkle(Urun yeni, int maxKapasite) {
        if (toplamAdet + yeni.getAdet() > maxKapasite) {
            return false;
        }
        IlacDugum yeniDugum = new IlacDugum(yeni);
        yeniDugum.sonraki = bas;
        bas = yeniDugum;
        toplamAdet += yeni.getAdet();
        return true;
    }

    public int getToplamAdet() {
        return toplamAdet;
    }

    public List<Depo> getDepolar() {
        return depolar;
    }

    public void ilaclariGoster() {
        IlacDugum temp = bas;
        while (temp != null) {
            System.out.println(temp.urun.getId() + " - " + temp.urun.getAd() + " | Adet: " + temp.urun.getAdet());
            temp = temp.sonraki;
        }
    }
}
