package depo;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class Graf {
    private int depoSayisi;
    private List<List<Integer>> komsuListesi;

    public Graf(int depoSayisi) {
        this.depoSayisi = depoSayisi;
        komsuListesi = new ArrayList<>();
        for (int i = 0; i < depoSayisi; i++) {
            komsuListesi.add(new ArrayList<>());
        }
    }

    // Depolar arasina yol ekleme
    public void yolEkle(int u, int v) {
        komsuListesi.get(u).add(v);
        komsuListesi.get(v).add(u);
    }

    // BFS ile en az aktarmali yolu bulma
    public int enKisaYolBFS(int baslangic, int hedef) {
        if (baslangic == hedef)
            return 0;

        boolean[] ziyaretEdildi = new boolean[depoSayisi];
        Queue<Integer> kuyruk = new LinkedList<>();

        ziyaretEdildi[baslangic] = true;
        kuyruk.add(baslangic);

        int adimSayisi = 0;

        while (!kuyruk.isEmpty()) {
            int boyut = kuyruk.size();
            adimSayisi++;

            for (int i = 0; i < boyut; i++) {
                int mevcut = kuyruk.poll();

                for (int komsu : komsuListesi.get(mevcut)) {
                    if (komsu == hedef) {
                        return adimSayisi; // Kaç depo aktarmayla gidildiğini döner
                    }
                    if (!ziyaretEdildi[komsu]) {
                        ziyaretEdildi[komsu] = true;
                        kuyruk.add(komsu);
                    }
                }
            }
        }

        return -1; // Yol yoksa
    }

    // BFS ile başlangıçtan hedefe en kısa aktarma rotasını (düğüm indeksleri olarak) döndürür
    public List<Integer> enKisaRotaBFS(int baslangic, int hedef) {
        List<Integer> rota = new ArrayList<>();
        if (baslangic < 0 || hedef < 0 || baslangic >= depoSayisi || hedef >= depoSayisi) {
            return rota;
        }
        if (baslangic == hedef) {
            rota.add(baslangic);
            return rota;
        }

        boolean[] ziyaretEdildi = new boolean[depoSayisi];
        int[] ebeveyn = new int[depoSayisi];
        java.util.Arrays.fill(ebeveyn, -1);
        Queue<Integer> kuyruk = new LinkedList<>();

        ziyaretEdildi[baslangic] = true;
        kuyruk.add(baslangic);

        while (!kuyruk.isEmpty()) {
            int mevcut = kuyruk.poll();
            for (int komsu : komsuListesi.get(mevcut)) {
                if (!ziyaretEdildi[komsu]) {
                    ziyaretEdildi[komsu] = true;
                    ebeveyn[komsu] = mevcut;
                    if (komsu == hedef) {
                        int adim = hedef;
                        while (adim != -1) {
                            rota.add(0, adim);
                            adim = ebeveyn[adim];
                        }
                        return rota;
                    }
                    kuyruk.add(komsu);
                }
            }
        }
        return rota;
    }
}
