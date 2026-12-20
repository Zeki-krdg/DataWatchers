package depo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class Graf {
    private int dugumSayisi;
    private List<List<Integer>> komsular;

    public Graf(int dugumSayisi) {
        this.dugumSayisi = dugumSayisi;
        this.komsular = new ArrayList<>();
        for (int i = 0; i < dugumSayisi; i++) {
            komsular.add(new ArrayList<>());
        }
    }

    public void yolEkle(int u, int v) {
        if (u >= 0 && u < dugumSayisi && v >= 0 && v < dugumSayisi) {
            komsular.get(u).add(v);
            komsular.get(v).add(u);
        }
    }

    public List<Integer> enKisaYolBFS(int baslangic, int hedef) {
        List<Integer> rota = new ArrayList<>();
        if (baslangic < 0 || baslangic >= dugumSayisi || hedef < 0 || hedef >= dugumSayisi) {
            return rota;
        }

        boolean[] ziyaret = new boolean[dugumSayisi];
        int[] ebeveyn = new int[dugumSayisi];
        Arrays.fill(ebeveyn, -1);

        Queue<Integer> kuyruk = new LinkedList<>();
        ziyaret[baslangic] = true;
        kuyruk.add(baslangic);

        while (!kuyruk.isEmpty()) {
            int suan = kuyruk.poll();
            if (suan == hedef) {
                break;
            }
            for (int komsu : komsular.get(suan)) {
                if (!ziyaret[komsu]) {
                    ziyaret[komsu] = true;
                    ebeveyn[komsu] = suan;
                    kuyruk.add(komsu);
                }
            }
        }

        if (!ziyaret[hedef]) {
            return rota;
        }

        for (int adim = hedef; adim != -1; adim = ebeveyn[adim]) {
            rota.add(adim);
        }
        Collections.reverse(rota);
        return rota;
    }
}
