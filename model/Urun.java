package model;

import java.util.Objects;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Urun varlık (entity) sınıfı.
 * Sistemdeki ürün bilgilerini ve stok durumunu temsil eder.
 */
public class Urun implements Comparable<Urun> {
    private int id;
    private String ad;
    private String kategori;
    private double fiyat;
    private int adet;
    private int kritikSeviye;
    private int depoId;
    private final Map<Integer, Integer> depoStoklari = new LinkedHashMap<>();

    public Urun() {
    }

    public Urun(int id, String ad, String kategori, double fiyat, int adet, int kritikSeviye, int depoId) {
        this.id = id;
        this.ad = ad;
        this.kategori = kategori;
        this.fiyat = fiyat;
        this.adet = adet;
        this.kritikSeviye = kritikSeviye;
        this.depoId = depoId;
        if (depoId > 0 && adet > 0) {
            depoStoklari.put(depoId, adet);
        }
    }

    // --- Getter ve Setter Metotları ---

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getAd() {
        return ad;
    }

    public void setAd(String ad) {
        this.ad = ad;
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        this.kategori = kategori;
    }

    public double getFiyat() {
        return fiyat;
    }

    public void setFiyat(double fiyat) {
        this.fiyat = fiyat;
    }

    public int getAdet() {
        return depoStoklari.values().stream().mapToInt(Integer::intValue).sum();
    }

    public void setAdet(int adet) {
        setDepoStok(depoId, adet);
    }

    public int getKritikSeviye() {
        return kritikSeviye;
    }

    public void setKritikSeviye(int kritikSeviye) {
        this.kritikSeviye = kritikSeviye;
    }

    public int getDepoId() {
        return depoId;
    }

    public void setDepoId(int depoId) {
        this.depoId = depoId;
        if (depoId > 0 && depoStoklari.isEmpty() && adet > 0) {
            depoStoklari.put(depoId, adet);
        }
    }

    public int getDepoAdedi(int depoId) {
        return depoStoklari.getOrDefault(depoId, 0);
    }

    public void setDepoStok(int depoId, int miktar) {
        if (depoId <= 0) {
            throw new IllegalArgumentException("Depo ID pozitif olmalıdır.");
        }
        if (miktar < 0) {
            throw new IllegalArgumentException("Stok miktarı negatif olamaz.");
        }
        if (miktar == 0) {
            depoStoklari.remove(depoId);
            if (this.depoId == depoId && !depoStoklari.isEmpty()) {
                this.depoId = depoStoklari.keySet().iterator().next();
            }
        } else {
            depoStoklari.put(depoId, miktar);
            if (this.depoId <= 0 || !depoStoklari.containsKey(this.depoId)) {
                this.depoId = depoId;
            }
        }
        adet = getAdet();
    }

    /**
     * Belirtilen miktarda ürünü kaynak depodan hedef depoya aktarır.
     * Hem kaynak hem hedef depo stoklarını ve ana depoId alanını tutarlı biçimde günceller.
     */
    public void transferEt(int kaynakDepoId, int hedefDepoId, int miktar) {
        if (kaynakDepoId <= 0 || hedefDepoId <= 0) {
            throw new IllegalArgumentException("Kaynak ve hedef depo ID pozitif olmalıdır.");
        }
        if (kaynakDepoId == hedefDepoId) {
            throw new IllegalArgumentException("Kaynak ve hedef depo aynı olamaz.");
        }
        if (miktar <= 0) {
            throw new IllegalArgumentException("Transfer miktarı pozitif olmalıdır.");
        }
        int kaynakStok = getDepoAdedi(kaynakDepoId);
        if (miktar > kaynakStok) {
            throw new IllegalArgumentException("Yetersiz stok! Kaynak depoda " + kaynakStok + " adet var.");
        }

        int kalanKaynak = kaynakStok - miktar;
        int yeniHedef = getDepoAdedi(hedefDepoId) + miktar;

        if (kalanKaynak == 0) {
            depoStoklari.remove(kaynakDepoId);
        } else {
            depoStoklari.put(kaynakDepoId, kalanKaynak);
        }
        depoStoklari.put(hedefDepoId, yeniHedef);

        if (this.depoId <= 0 || !depoStoklari.containsKey(this.depoId)) {
            this.depoId = hedefDepoId;
        }
        this.adet = getAdet();
    }

    public Map<Integer, Integer> getDepoStoklari() {
        return Collections.unmodifiableMap(depoStoklari);
    }

    // --- Yardımcı Metotlar ---

    /**
     * Ürün stok miktarının kritik seviyede veya altında olup olmadığını kontrol eder.
     */
    public boolean isKritikSeviyede() {
        return this.adet <= this.kritikSeviye;
    }

    /**
     * CSV dosyasına yazılacak satır formatını üretir.
     * Format: id,ad,kategori,fiyat,adet,kritikSeviye,depoId
     */
    public String toCSV() {
        StringBuilder stokDagilimi = new StringBuilder();
        for (Map.Entry<Integer, Integer> stok : depoStoklari.entrySet()) {
            if (stokDagilimi.length() > 0) {
                stokDagilimi.append('|');
            }
            stokDagilimi.append(stok.getKey()).append(':').append(stok.getValue());
        }
        return id + "," + ad + "," + kategori + "," + fiyat + "," + getAdet() + "," + kritikSeviye + "," + depoId + "," + stokDagilimi;
    }

    /**
     * CSV satırından Urun nesnesi üretir.
     * 
     * @param csvSatir Virgülle ayrılmış CSV satırı
     * @return Yeni Urun nesnesi
     */
    public static Urun fromCSV(String csvSatir) {
        if (csvSatir == null || csvSatir.trim().isEmpty()) {
            return null;
        }
        String[] parcalar = csvSatir.split(",", -1);
        if (parcalar.length < 7) {
            throw new IllegalArgumentException("Geçersiz Urun CSV satırı (en az 7 sütun bekleniyor): " + csvSatir);
        }
        // Başlık satırı (header) kontrolü
        if (parcalar[0].trim().equalsIgnoreCase("id")) {
            return null;
        }
        int id = Integer.parseInt(parcalar[0].trim());
        String ad = parcalar[1].trim();
        String kategori = parcalar[2].trim();
        double fiyat = Double.parseDouble(parcalar[3].trim());
        int adet = Integer.parseInt(parcalar[4].trim());
        int kritikSeviye = Integer.parseInt(parcalar[5].trim());
        int depoId = Integer.parseInt(parcalar[6].trim());

        Urun urun = new Urun(id, ad, kategori, fiyat, adet, kritikSeviye, depoId);
        if (parcalar.length >= 8 && !parcalar[7].trim().isEmpty()) {
            urun.depoStoklari.clear();
            for (String depoStok : parcalar[7].split("\\|")) {
                String[] degerler = depoStok.split(":");
                if (degerler.length != 2) {
                    throw new IllegalArgumentException("Geçersiz depo stok dağılımı: " + depoStok);
                }
                int stokDepoId = Integer.parseInt(degerler[0].trim());
                int stokMiktari = Integer.parseInt(degerler[1].trim());
                if (stokDepoId <= 0 || stokMiktari <= 0) {
                    throw new IllegalArgumentException("Depo ID ve stok miktarı pozitif olmalıdır.");
                }
                urun.depoStoklari.put(stokDepoId, stokMiktari);
            }
            urun.adet = urun.getAdet();
        }
        return urun;
    }

    @Override
    public String toString() {
        return "Urun{" +
                "id=" + id +
                ", ad='" + ad + '\'' +
                ", kategori='" + kategori + '\'' +
                ", fiyat=" + fiyat +
                ", adet=" + adet +
                ", kritikSeviye=" + kritikSeviye +
                ", depoId=" + depoId +
                ", depoStoklari=" + depoStoklari +
                (isKritikSeviyede() ? " [KRİTİK STOK!]" : "") +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Urun urun = (Urun) o;
        return id == urun.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public int compareTo(Urun diger) {
        return Integer.compare(this.id, diger.id);
    }
}
