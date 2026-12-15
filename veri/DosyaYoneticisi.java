package veri;

import model.Depo;
import model.Kullanici;
import model.StokHareketi;
import model.Urun;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * CSV dosyalarından veri okuma ve CSV dosyalarına veri yazma işlemlerini yönetir.
 */
public class DosyaYoneticisi {

    // =========================================================================
    // Ürün CSV İşlemleri
    // =========================================================================

    /**
     * CSV dosyasındaki tüm ürünleri okuyup liste olarak döner.
     *
     * @param dosyaYolu CSV dosyasının yolu (örn: "data/urunler.csv")
     * @return Okunan {@link Urun} nesnelerinin listesi
     */
    public static List<Urun> urunleriYukle(String dosyaYolu) {
        List<Urun> liste = new ArrayList<>();
        File dosya = new File(dosyaYolu);
        if (!dosya.exists()) {
            return liste;
        }

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(dosya), StandardCharsets.UTF_8))) {
            String satir;
            while ((satir = br.readLine()) != null) {
                if (satir.trim().isEmpty()) {
                    continue;
                }
                Urun urun = Urun.fromCSV(satir);
                if (urun != null) {
                    liste.add(urun);
                }
            }
        } catch (Exception e) {
            System.err.println("Ürünler yüklenirken hata oluştu: " + e.getMessage());
        }
        return liste;
    }

    /**
     * Verilen ürün listesini CSV dosyasına yazar.
     *
     * @param urunler   Kaydedilecek ürün listesi
     * @param dosyaYolu Hedef dosya yolu
     */
    public static void urunleriKaydet(List<Urun> urunler, String dosyaYolu) {
        File dosya = new File(dosyaYolu);
        File ustKlasor = dosya.getParentFile();
        if (ustKlasor != null && !ustKlasor.exists()) {
            ustKlasor.mkdirs();
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(dosya), StandardCharsets.UTF_8))) {
            // Başlık satırı
            bw.write("id,ad,kategori,fiyat,adet,kritikSeviye,depoId,depoStoklari");
            bw.newLine();

            if (urunler != null) {
                for (Urun u : urunler) {
                    bw.write(u.toCSV());
                    bw.newLine();
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Ürünler kaydedilemedi: " + e.getMessage(), e);
        }
    }

    // =========================================================================
    // Depo CSV İşlemleri
    // =========================================================================

    /**
     * CSV dosyasındaki tüm depoları okuyup liste olarak döner.
     *
     * @param dosyaYolu CSV dosyasının yolu (örn: "data/depolar.csv")
     * @return Okunan {@link Depo} nesnelerinin listesi
     */
    public static List<Depo> depolariYukle(String dosyaYolu) {
        List<Depo> liste = new ArrayList<>();
        File dosya = new File(dosyaYolu);
        if (!dosya.exists()) {
            return liste;
        }

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(dosya), StandardCharsets.UTF_8))) {
            String satir;
            while ((satir = br.readLine()) != null) {
                if (satir.trim().isEmpty()) {
                    continue;
                }
                Depo depo = Depo.fromCSV(satir);
                if (depo != null) {
                    liste.add(depo);
                }
            }
        } catch (Exception e) {
            System.err.println("Depolar yüklenirken hata oluştu: " + e.getMessage());
        }
        return liste;
    }

    /**
     * Verilen depo listesini CSV dosyasına yazar.
     *
     * @param depolar   Kaydedilecek depo listesi
     * @param dosyaYolu Hedef dosya yolu
     */
    public static void depolariKaydet(List<Depo> depolar, String dosyaYolu) {
        File dosya = new File(dosyaYolu);
        File ustKlasor = dosya.getParentFile();
        if (ustKlasor != null && !ustKlasor.exists()) {
            ustKlasor.mkdirs();
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(dosya), StandardCharsets.UTF_8))) {
            // Başlık satırı
            bw.write("id,ad,kapasite,konum");
            bw.newLine();

            if (depolar != null) {
                for (Depo d : depolar) {
                    bw.write(d.toCSV());
                    bw.newLine();
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Depolar kaydedilemedi: " + e.getMessage(), e);
        }
    }

    // =========================================================================
    // Stok Hareketi CSV İşlemleri
    // =========================================================================

    public static List<StokHareketi> hareketleriYukle(String dosyaYolu) {
        List<StokHareketi> liste = new ArrayList<>();
        File dosya = new File(dosyaYolu);
        if (!dosya.exists()) {
            return liste;
        }

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(dosya), StandardCharsets.UTF_8))) {
            String satir;
            while ((satir = br.readLine()) != null) {
                if (satir.trim().isEmpty()) {
                    continue;
                }
                StokHareketi hareket = StokHareketi.fromCSV(satir);
                if (hareket != null) {
                    liste.add(hareket);
                }
            }
        } catch (Exception e) {
            System.err.println("Stok hareketleri yüklenirken hata oluştu: " + e.getMessage());
        }
        return liste;
    }

    public static void hareketleriKaydet(List<StokHareketi> hareketler, String dosyaYolu) {
        File dosya = new File(dosyaYolu);
        File ustKlasor = dosya.getParentFile();
        if (ustKlasor != null && !ustKlasor.exists()) {
            ustKlasor.mkdirs();
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(dosya), StandardCharsets.UTF_8))) {
            bw.write("urunId,tur,miktar,tarih,kaynakDepoId,hedefDepoId");
            bw.newLine();

            if (hareketler != null) {
                for (StokHareketi sh : hareketler) {
                    bw.write(sh.toCSV());
                    bw.newLine();
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Stok hareketleri kaydedilemedi: " + e.getMessage(), e);
        }
    }

    // =========================================================================
    // Kullanıcı CSV İşlemleri
    // =========================================================================

    public static List<Kullanici> kullanicilariYukle(String dosyaYolu) {
        List<Kullanici> liste = new ArrayList<>();
        File dosya = new File(dosyaYolu);
        if (!dosya.exists()) {
            return liste;
        }

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(dosya), StandardCharsets.UTF_8))) {
            String satir;
            while ((satir = br.readLine()) != null) {
                if (satir.trim().isEmpty()) {
                    continue;
                }
                Kullanici k = Kullanici.fromCSV(satir);
                if (k != null) {
                    liste.add(k);
                }
            }
        } catch (Exception e) {
            System.err.println("Kullanıcılar yüklenirken hata oluştu: " + e.getMessage());
        }
        return liste;
    }

    public static void kullanicilariKaydet(List<Kullanici> kullanicilar, String dosyaYolu) {
        File dosya = new File(dosyaYolu);
        File ustKlasor = dosya.getParentFile();
        if (ustKlasor != null && !ustKlasor.exists()) {
            ustKlasor.mkdirs();
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(dosya), StandardCharsets.UTF_8))) {
            bw.write("tcKimlik,adSoyad,sifreHash,kayitTarihi");
            bw.newLine();

            if (kullanicilar != null) {
                for (Kullanici k : kullanicilar) {
                    bw.write(k.toCSV());
                    bw.newLine();
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Kullanıcılar kaydedilemedi: " + e.getMessage(), e);
        }
    }
}
