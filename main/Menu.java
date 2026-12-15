package main;

import model.Depo;
import model.StokHareketi;
import model.Urun;
import veri.DosyaYoneticisi;
import veri.HashTable;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

/**
 * DataWatchers Sistemi - Konsol Menü Arayüzü.
 * Sade, şık, ANSI renkli ve Unicode çerçeveli terminal arayüzü.
 */
public class Menu {

    // Veri Dosyaları Yolları
    private static final File PROJE_KOKU = kokDizinBul();
    private static final String DOSYA_URUNLER = new File(PROJE_KOKU, "data/urunler.csv").getPath();
    private static final String DOSYA_DEPOLAR = new File(PROJE_KOKU, "data/depolar.csv").getPath();
    private static final String DOSYA_HAREKETLER = new File(PROJE_KOKU, "data/stok_hareketleri.csv").getPath();

    private static File kokDizinBul() {
        File cwd = new File(".").getAbsoluteFile();
        if (new File(cwd, "data").isDirectory()) {
            return cwd;
        }
        try {
            File codeLocation = new File(Menu.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File dir = codeLocation.isFile() ? codeLocation.getParentFile() : codeLocation;
            for (int i = 0; i < 4 && dir != null; i++) {
                if (new File(dir, "data").isDirectory()) {
                    return dir;
                }
                dir = dir.getParentFile();
            }
        } catch (Exception ignored) {
        }
        return cwd;
    }

    private final Scanner scanner;
    private final HashTable urunTablosu;
    private final List<Depo> depolar;
    private final List<StokHareketi> stokHareketleri;

    public Menu() {
        this.scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        this.urunTablosu = new HashTable();
        this.depolar = new ArrayList<>();
        this.stokHareketleri = new ArrayList<>();
    }

    // =========================================================================
    // Ana Çalıştırma Döngüsü
    // =========================================================================

    public void calistir() {
        verileriYukle();

        boolean calisiyor = true;
        while (calisiyor) {
            verileriYukle();
            temizle();
            bannerGoster();
            anaMenuGoster();

            int secim = intOku("  Seçiminiz: ", 0, 6);
            verileriYukle();
            switch (secim) {
                case 1 -> urunIslemleriMenusu();
                case 2 -> stokHareketleriMenusu();
                case 3 -> depoYonetimiMenusu();
                case 4 -> aramaSiralamaMenusu();
                case 5 -> raporlarMenusu();
                case 6 -> webSunucusunuBaslatEkrani();
                case 0 -> {
                    temizle();
                    cikisEkrani();
                    calisiyor = false;
                }
                default -> hata("Geçersiz seçim yaptınız!");
            }
        }
    }

    // =========================================================================
    // Veri Yükleme ve Kaydetme
    // =========================================================================

    private void verileriYukle() {
        List<Urun> yuklenenUrunler = DosyaYoneticisi.urunleriYukle(DOSYA_URUNLER);
        urunTablosu.temizle();
        for (Urun u : yuklenenUrunler) {
            urunTablosu.ekle(u.getId(), u);
        }

        depolar.clear();
        depolar.addAll(DosyaYoneticisi.depolariYukle(DOSYA_DEPOLAR));

        stokHareketleri.clear();
        stokHareketleri.addAll(DosyaYoneticisi.hareketleriYukle(DOSYA_HAREKETLER));
    }

    private void verileriKaydet() {
        DosyaYoneticisi.urunleriKaydet(urunTablosu.hepsiniAl(), DOSYA_URUNLER);
        DosyaYoneticisi.depolariKaydet(depolar, DOSYA_DEPOLAR);
        DosyaYoneticisi.hareketleriKaydet(stokHareketleri, DOSYA_HAREKETLER);
    }

    // =========================================================================
    // Görsel Bileşenler & Başlıklar
    // =========================================================================

    private void bannerGoster() {
        int urunSayisi = urunTablosu.boyut();
        int depoSayisi = depolar.size();
        long kritikSayisi = urunTablosu.hepsiniAl().stream().filter(Urun::isKritikSeviyede).count();

        System.out.println(Renk.PARLAK_CYAN + "  ╔══════════════════════════════════════════════════════════════════╗" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  ║" + Renk.PARLAK_BEYAZ + "                  📦 DataWatchers  v1.0                           " + Renk.PARLAK_CYAN + "║" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  ║" + Renk.CYAN + "          Ürün ve Depo Stok Yönetim Sistemi                       " + Renk.PARLAK_CYAN + "║" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  ╚══════════════════════════════════════════════════════════════════╝" + Renk.SIFIRLA);
        System.out.println("   " + Renk.SILIK + "Durum: " + Renk.SIFIRLA +
                Renk.PARLAK_BEYAZ + depoSayisi + " Depo" + Renk.SIFIRLA + "  │  " +
                Renk.PARLAK_BEYAZ + urunSayisi + " Ürün" + Renk.SIFIRLA + "  │  " +
                (kritikSayisi > 0 ? (Renk.PARLAK_SARI + "⚠ " + kritikSayisi + " Kritik Stok" + Renk.SIFIRLA) : (Renk.PARLAK_YESIL + "✓ Stoklar Normal" + Renk.SIFIRLA)));
        System.out.println();
    }

    private void anaMenuGoster() {
        System.out.println(Renk.PARLAK_CYAN + "  ┌─ ANA MENÜ ─────────────────────────────────────────────────────┐" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │                                                                │" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA + "  " + Renk.PARLAK_SARI + "[1]" + Renk.SIFIRLA + "  Ürün İşlemleri          " + Renk.SILIK + "(Ekle, Sil, Güncelle, Listele)   " + Renk.PARLAK_CYAN + "│" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA + "  " + Renk.PARLAK_SARI + "[2]" + Renk.SIFIRLA + "  Stok Hareketleri        " + Renk.SILIK + "(Giriş, Çıkış, Transfer)         " + Renk.PARLAK_CYAN + "│" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA + "  " + Renk.PARLAK_SARI + "[3]" + Renk.SIFIRLA + "  Depo Yönetimi           " + Renk.SILIK + "(Depo Ekle, Listele, İncele)     " + Renk.PARLAK_CYAN + "│" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA + "  " + Renk.PARLAK_SARI + "[4]" + Renk.SIFIRLA + "  Arama & Sıralama        " + Renk.SILIK + "(ID/Ad Arama, Fiyat Sıralama)    " + Renk.PARLAK_CYAN + "│" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA + "  " + Renk.PARLAK_SARI + "[5]" + Renk.SIFIRLA + "  Raporlar                " + Renk.SILIK + "(Kritik Stok, Doluluk, Özet)     " + Renk.PARLAK_CYAN + "│" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA + "  " + Renk.PARLAK_CYAN + "[6]" + Renk.SIFIRLA + "  🌐 Web Arayüzünü Başlat " + Renk.SILIK + "(Tarayıcı: localhost:8080)     " + Renk.PARLAK_CYAN + "│" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │                                                                │" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA + "  " + Renk.PARLAK_KIRMIZI + "[0]" + Renk.SIFIRLA + "  Kaydet ve Çıkış                                          " + Renk.PARLAK_CYAN + "│" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │                                                                │" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  └────────────────────────────────────────────────────────────────┘" + Renk.SIFIRLA);
        System.out.println();
    }

    private void altMenuBasligi(String baslikMetni) {
        System.out.println(Renk.PARLAK_CYAN + "  ┌─ " + baslikMetni + " " + "─".repeat(Math.max(2, 60 - baslikMetni.length())) + "┐" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA);
    }

    private void altMenuBitir() {
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA + "  " + Renk.PARLAK_KIRMIZI + "[0]" + Renk.SIFIRLA + "  ← Ana Menüye Dön");
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  └────────────────────────────────────────────────────────────────┘" + Renk.SIFIRLA);
        System.out.println();
    }

    private void altMenuSatir(String numara, String baslik, String aciklama) {
        String formatli = String.format("  " + Renk.PARLAK_SARI + "[%s]" + Renk.SIFIRLA + "  %-22s " + Renk.SILIK + "%-30s" + Renk.SIFIRLA, numara, baslik, aciklama);
        System.out.println(Renk.PARLAK_CYAN + "  │" + Renk.SIFIRLA + formatli + Renk.PARLAK_CYAN + "│" + Renk.SIFIRLA);
    }

    // =========================================================================
    // 1. ÜRÜN İŞLEMLERİ MENÜSÜ
    // =========================================================================

    private void urunIslemleriMenusu() {
        boolean devam = true;
        while (devam) {
            temizle();
            altMenuBasligi("ÜRÜN İŞLEMLERİ");
            altMenuSatir("1", "Tüm Ürünleri Listele", "Tablo halinde göster");
            altMenuSatir("2", "Yeni Ürün Ekle", "Hash Table'a ekler");
            altMenuSatir("3", "Ürün Bilgisi Güncelle", "Fiyat, adet veya seviye");
            altMenuSatir("4", "Ürün Sil", "ID ile tablodan kaldırır");
            altMenuSatir("5", "ID ile Ürün Sorgula", "O(1) Hash Table sorgusu");
            altMenuBitir();

            int secim = intOku("  Seçiminiz: ", 0, 5);
            verileriYukle();
            switch (secim) {
                case 1 -> urunleriListeleEkrani();
                case 2 -> urunEkleEkrani();
                case 3 -> urunGuncelleEkrani();
                case 4 -> urunSilEkrani();
                case 5 -> urunSorgulaEkrani();
                case 0 -> devam = false;
            }
        }
    }

    private void urunleriListeleEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === TÜM ÜRÜNLER (HASH TABLE VERİSİ) ===" + Renk.SIFIRLA);
        List<Urun> urunler = urunTablosu.hepsiniAl();
        urunTablosuGoster(urunler);
        bekle();
    }

    private void urunEkleEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === YENİ ÜRÜN EKLE ===" + Renk.SIFIRLA);
        System.out.println(Renk.SILIK + "  İptal etmek için ID yerine 0 yazabilirsiniz." + Renk.SIFIRLA);
        System.out.println();

        int id = intOku("  Ürün ID (örn: 106): ", 0, 999999);
        if (id == 0) return;

        if (urunTablosu.icerir(id)) {
            hata("Bu ID numarasına sahip bir ürün zaten mevcut: " + urunTablosu.bul(id).getAd());
            bekle();
            return;
        }

        String ad = stringOku("  Ürün Adı: ");
        String kategori = stringOku("  Kategori: ");
        double fiyat = doubleOku("  Fiyat (₺): ", 0.0);
        int adet = intOku("  Mevcut Stok Adedi: ", 0, 100000);
        int kritikSeviye = intOku("  Kritik Stok Seviyesi: ", 0, 10000);

        depoListesiOzetGoster();
        int depoId = intOku("  Bağlı Olduğu Depo ID: ", 1, 9999);
        if (depolar.stream().noneMatch(depo -> depo.getId() == depoId)) {
            hata("Depo bulunamadı.");
            bekle();
            return;
        }

        Urun yeniUrun = new Urun(id, ad, kategori, fiyat, adet, kritikSeviye, depoId);
        urunTablosu.ekle(id, yeniUrun);
        verileriKaydet();

        basari("Ürün başarıyla eklendi ve Hash Table'a kaydedildi!");
        bekle();
    }

    private void urunGuncelleEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === ÜRÜN GÜNCELLE ===" + Renk.SIFIRLA);
        int id = intOku("  Güncellenecek Ürün ID: ", 0, 999999);
        if (id == 0) return;

        Urun urun = urunTablosu.bul(id);
        if (urun == null) {
            hata("Bu ID'ye ait ürün bulunamadı!");
            bekle();
            return;
        }

        System.out.println();
        bilgi("Mevcut: " + urun.getAd() + " | Kategori: " + urun.getKategori() +
                " | Fiyat: " + urun.getFiyat() + "₺ | Adet: " + urun.getAdet() +
                " | Kritik: " + urun.getKritikSeviye() + " | Depo dağılımı: " + depoStokDagilimi(urun));
        System.out.println(Renk.SILIK + "  (Değiştirmek istemediğiniz alanları boş bırakabilirsiniz/enter'a basınız)" + Renk.SIFIRLA);
        System.out.println();

        String yeniAd = stringIstegeBagliOku("  Yeni Ad [" + urun.getAd() + "]: ", urun.getAd());
        String yeniKat = stringIstegeBagliOku("  Yeni Kategori [" + urun.getKategori() + "]: ", urun.getKategori());
        double yeniFiyat = doubleIstegeBagliOku("  Yeni Fiyat [" + urun.getFiyat() + "]: ", urun.getFiyat());
        int yeniKritik = intIstegeBagliOku("  Yeni Kritik Seviye [" + urun.getKritikSeviye() + "]: ", urun.getKritikSeviye());
        int yeniDepo = intIstegeBagliOku("  Yeni Depo ID [" + urun.getDepoId() + "]: ", urun.getDepoId());
        if (depolar.stream().noneMatch(depo -> depo.getId() == yeniDepo)) {
            hata("Depo bulunamadı.");
            bekle();
            return;
        }
        int mevcutDepoAdedi = urun.getDepoAdedi(yeniDepo);
        int yeniAdet = intIstegeBagliOku("  Depo #" + yeniDepo + " Yeni Stok Adedi [" + mevcutDepoAdedi + "]: ", mevcutDepoAdedi);

        urun.setAd(yeniAd);
        urun.setKategori(yeniKat);
        urun.setFiyat(yeniFiyat);
        urun.setKritikSeviye(yeniKritik);
        urun.setDepoId(yeniDepo);
        urun.setDepoStok(yeniDepo, yeniAdet);

        urunTablosu.ekle(id, urun);
        verileriKaydet();

        basari("Ürün bilgileri başarıyla güncellendi!");
        bekle();
    }

    private void urunSilEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === ÜRÜN SİL ===" + Renk.SIFIRLA);
        int id = intOku("  Silinecek Ürün ID: ", 0, 999999);
        if (id == 0) return;

        Urun urun = urunTablosu.bul(id);
        if (urun == null) {
            hata("Bu ID'ye ait ürün bulunamadı!");
            bekle();
            return;
        }

        uyari("Silinecek Ürün: " + urun.getAd() + " (Stok: " + urun.getAdet() + " adet)");
        String onay = stringOku("  Bu ürünü silmek istediğinize emin misiniz? (E/H): ");
        if (onay.equalsIgnoreCase("E")) {
            urunTablosu.sil(id);
            verileriKaydet();
            basari("Ürün başarıyla silindi.");
        } else {
            bilgi("Silme işlemi iptal edildi.");
        }
        bekle();
    }

    private void urunSorgulaEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === HASH TABLE İLE HIZLI ÜRÜN SORGULAMA [O(1)] ===" + Renk.SIFIRLA);
        int id = intOku("  Aranacak Ürün ID: ", 0, 999999);
        if (id == 0) return;

        long basla = System.nanoTime();
        Urun urun = urunTablosu.bul(id);
        long gecen = System.nanoTime() - basla;

        if (urun != null) {
            System.out.println();
            basari("Ürün Hash Table üzerinde " + gecen + " nanosaniyede bulundu!");
            tekUrunKartiGoster(urun);
        } else {
            hata("ID: " + id + " numaralı ürün Hash Table'da bulunamadı.");
        }
        bekle();
    }

    // =========================================================================
    // 2. STOK HAREKETLERİ MENÜSÜ
    // =========================================================================

    private void stokHareketleriMenusu() {
        boolean devam = true;
        while (devam) {
            temizle();
            altMenuBasligi("STOK HAREKETLERİ");
            altMenuSatir("1", "Stok Girişi Yap", "Depoya ürün ekleme");
            altMenuSatir("2", "Stok Çıkışı Yap", "Depodan ürün düşme");
            altMenuSatir("3", "Depolar Arası Transfer", "Bir depodan diğerine aktarma");
            altMenuSatir("4", "Hareket Geçmişini Listele", "Tüm geçmiş stok hareketleri");
            altMenuBitir();

            int secim = intOku("  Seçiminiz: ", 0, 4);
            verileriYukle();
            switch (secim) {
                case 1 -> stokGirisEkrani();
                case 2 -> stokCikisEkrani();
                case 3 -> stokTransferEkrani();
                case 4 -> stokHareketleriListeleEkrani();
                case 0 -> devam = false;
            }
        }
    }

    private void stokGirisEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === STOK GİRİŞİ YAP ===" + Renk.SIFIRLA);
        int id = intOku("  Ürün ID: ", 0, 999999);
        if (id == 0) return;

        Urun urun = urunTablosu.bul(id);
        if (urun == null) {
            hata("Ürün bulunamadı!");
            bekle();
            return;
        }

        int varsayilanDepo = urun.getDepoId();
        bilgi("Seçilen Ürün: " + urun.getAd() + " | Depo stok dağılımı: " + depoStokDagilimi(urun));
        depoListesiOzetGoster();
        int kaynakDepo = intIstegeBagliOku("  Giriş Yapılacak Depo ID [" + varsayilanDepo + "]: ", varsayilanDepo);
        if (depolar.stream().noneMatch(depo -> depo.getId() == kaynakDepo)) {
            hata("Depo bulunamadı.");
            bekle();
            return;
        }
        int mevcutStok = urun.getDepoAdedi(kaynakDepo);
        int miktar = intOku("  Giriş Yapılacak Miktar: ", 1, 1000000);

        urun.setDepoStok(kaynakDepo, mevcutStok + miktar);
        urunTablosu.ekle(id, urun);

        StokHareketi sh = new StokHareketi(id, StokHareketi.TUR_GIRIS, miktar, kaynakDepo, kaynakDepo);
        stokHareketleri.add(sh);
        verileriKaydet();

        basari("Stok girişi kaydedildi! Depo #" + kaynakDepo + " yeni stok: " + urun.getDepoAdedi(kaynakDepo) + " adet");
        bekle();
    }

    private void stokCikisEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === STOK ÇIKIŞI YAP ===" + Renk.SIFIRLA);
        int id = intOku("  Ürün ID: ", 0, 999999);
        if (id == 0) return;

        Urun urun = urunTablosu.bul(id);
        if (urun == null) {
            hata("Ürün bulunamadı!");
            bekle();
            return;
        }

        int varsayilanDepo = urun.getDepoId();
        bilgi("Seçilen Ürün: " + urun.getAd() + " | Depo stok dağılımı: " + depoStokDagilimi(urun));
        depoListesiOzetGoster();
        int kaynakDepo = intIstegeBagliOku("  Çıkış Yapılacak Depo ID [" + varsayilanDepo + "]: ", varsayilanDepo);
        int mevcutStok = urun.getDepoAdedi(kaynakDepo);
        if (mevcutStok <= 0) {
            hata("Seçilen depoda bu ürün için stok bulunmuyor.");
            bekle();
            return;
        }
        int miktar = intOku("  Çıkış Yapılacak Miktar (1-" + mevcutStok + "): ", 1, mevcutStok);

        urun.setDepoStok(kaynakDepo, mevcutStok - miktar);
        urunTablosu.ekle(id, urun);

        StokHareketi sh = new StokHareketi(id, StokHareketi.TUR_CIKIS, miktar, kaynakDepo, kaynakDepo);
        stokHareketleri.add(sh);
        verileriKaydet();

        basari("Stok çıkışı kaydedildi! Depo #" + kaynakDepo + " kalan stok: " + urun.getDepoAdedi(kaynakDepo) + " adet");
        if (urun.isKritikSeviyede()) {
            uyari("DİKKAT: Ürün kritik stok seviyesine (" + urun.getKritikSeviye() + ") veya altına indi!");
        }
        bekle();
    }

    private void stokTransferEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === DEPOLAR ARASI TRANSFER ===" + Renk.SIFIRLA);
        int id = intOku("  Transfer Edilecek Ürün ID: ", 0, 999999);
        if (id == 0) return;

        Urun urun = urunTablosu.bul(id);
        if (urun == null) {
            hata("Ürün bulunamadı!");
            bekle();
            return;
        }

        int varsayilanKaynakDepo = urun.getDepoId();
        bilgi("Ürün: " + urun.getAd() + " | Depo stok dağılımı: " + depoStokDagilimi(urun));
        depoListesiOzetGoster();

        int kaynakDepo = intIstegeBagliOku("  Kaynak Depo ID [" + varsayilanKaynakDepo + "]: ", varsayilanKaynakDepo);
        int kaynakStok = urun.getDepoAdedi(kaynakDepo);
        if (kaynakStok <= 0) {
            hata("Seçilen kaynak depoda bu ürün için stok bulunmuyor.");
            bekle();
            return;
        }
        int hedefDepoId = intOku("  Hedef Depo ID: ", 1, 9999);
        if (hedefDepoId == kaynakDepo) {
            uyari("Hedef depo ile kaynak depo aynı olamaz!");
            bekle();
            return;
        }
        if (depolar.stream().noneMatch(depo -> depo.getId() == hedefDepoId)) {
            hata("Hedef depo bulunamadı.");
            bekle();
            return;
        }

        int miktar = intOku("  Transfer Edilecek Miktar (1-" + kaynakStok + "): ", 1, kaynakStok);
        urun.transferEt(kaynakDepo, hedefDepoId, miktar);
        urunTablosu.ekle(id, urun);

        StokHareketi sh = new StokHareketi(id, StokHareketi.TUR_TRANSFER, miktar, kaynakDepo, hedefDepoId);
        stokHareketleri.add(sh);
        verileriKaydet();

        basari(miktar + " adet transfer edildi. Kaynakta " + urun.getDepoAdedi(kaynakDepo) +
                ", hedefte " + urun.getDepoAdedi(hedefDepoId) + " adet kaldı.");
        bekle();
    }

    private void stokHareketleriListeleEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === GEÇMİŞ STOK HAREKETLERİ LİSTESİ ===" + Renk.SIFIRLA);
        stokHareketiTablosuGoster(stokHareketleri);
        bekle();
    }

    // =========================================================================
    // 3. DEPO YÖNETİMİ MENÜSÜ
    // =========================================================================

    private void depoYonetimiMenusu() {
        boolean devam = true;
        while (devam) {
            temizle();
            altMenuBasligi("DEPO YÖNETİMİ");
            altMenuSatir("1", "Tüm Depoları Listele", "Kapasite ve konumlar");
            altMenuSatir("2", "Yeni Depo Ekle", "Sisteme depo tanımlama");
            altMenuSatir("3", "Depodaki Ürünleri Gör", "Depo bazlı ürün listesi");
            altMenuBitir();

            int secim = intOku("  Seçiminiz: ", 0, 3);
            verileriYukle();
            switch (secim) {
                case 1 -> depolariListeleEkrani();
                case 2 -> depoEkleEkrani();
                case 3 -> depodakiUrunleriGorEkrani();
                case 0 -> devam = false;
            }
        }
    }

    private void depolariListeleEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === DEPO LİSTESİ ===" + Renk.SIFIRLA);
        depoTablosuGoster(depolar);
        bekle();
    }

    private void depoEkleEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === YENİ DEPO EKLE ===" + Renk.SIFIRLA);
        int id = intOku("  Depo ID (örn: 4): ", 0, 9999);
        if (id == 0) return;

        for (Depo d : depolar) {
            if (d.getId() == id) {
                hata("Bu ID ile bir depo zaten mevcut: " + d.getAd());
                bekle();
                return;
            }
        }

        String ad = stringOku("  Depo Adı: ");
        int kapasite = intOku("  Depo Kapasitesi (adet): ", 1, 1000000);
        String konum = stringOku("  Konum (Şehir/Bölge): ");

        Depo yeniDepo = new Depo(id, ad, kapasite, konum);
        depolar.add(yeniDepo);
        verileriKaydet();

        basari("Yeni depo sisteme başarıyla kaydedildi!");
        bekle();
    }

    private void depodakiUrunleriGorEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === DEPO BAZLI ÜRÜN LİSTELEME ===" + Renk.SIFIRLA);
        depoListesiOzetGoster();

        int secilenDepoId = intOku("  Listelemek istediğiniz Depo ID: ", 0, 9999);
        if (secilenDepoId == 0) return;

        List<Urun> depodakiUrunler = new ArrayList<>();
        for (Urun u : urunTablosu.hepsiniAl()) {
            if (u.getDepoAdedi(secilenDepoId) > 0) {
                depodakiUrunler.add(u);
            }
        }

        System.out.println();
        bilgi("Depo #" + secilenDepoId + " bünyesindeki ürünler listeleniyor:");
        urunTablosuGoster(depodakiUrunler);
        bekle();
    }

    // =========================================================================
    // 4. ARAMA & SIRALAMA MENÜSÜ
    // =========================================================================

    private void aramaSiralamaMenusu() {
        boolean devam = true;
        while (devam) {
            temizle();
            altMenuBasligi("ARAMA & SIRALAMA İŞLEMLERİ");
            altMenuSatir("1", "ID ile Doğrudan Ara", "Hash Table O(1) Hızlı Arama");
            altMenuSatir("2", "Ada Göre Arama", "İsim içinde kelime arama");
            altMenuSatir("3", "Fiyata Göre Sırala (Artan)", "Düşükten yükseğe fiyat listesi");
            altMenuSatir("4", "Fiyata Göre Sırala (Azalan)", "Yüksekten düşüğe fiyat listesi");
            altMenuSatir("5", "Kategoriye Göre Filtrele", "Kategori bazlı filtreleme");
            altMenuBitir();

            int secim = intOku("  Seçiminiz: ", 0, 5);
            verileriYukle();
            switch (secim) {
                case 1 -> urunSorgulaEkrani();
                case 2 -> adaGoreAramaEkrani();
                case 3 -> fiyataGoreSiralaEkrani(true);
                case 4 -> fiyataGoreSiralaEkrani(false);
                case 5 -> kategoriyeGoreFiltreleEkrani();
                case 0 -> devam = false;
            }
        }
    }

    private void adaGoreAramaEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === ADA GÖRE ÜRÜN ARAMA ===" + Renk.SIFIRLA);
        String aranan = stringOku("  Aranacak kelime veya ürün adı: ").toLowerCase();

        List<Urun> bulunanlar = new ArrayList<>();
        for (Urun u : urunTablosu.hepsiniAl()) {
            if (u.getAd().toLowerCase().contains(aranan)) {
                bulunanlar.add(u);
            }
        }

        System.out.println();
        if (bulunanlar.isEmpty()) {
            uyari("'" + aranan + "' ifadesini içeren hiçbir ürün bulunamadı.");
        } else {
            basari(bulunanlar.size() + " adet eşleşen ürün bulundu:");
            urunTablosuGoster(bulunanlar);
        }
        bekle();
    }

    private void fiyataGoreSiralaEkrani(boolean artanMi) {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === FİYATA GÖRE SIRALANMIŞ ÜRÜNLER (" +
                (artanMi ? "ARTAN" : "AZALAN") + ") ===" + Renk.SIFIRLA);

        List<Urun> liste = new ArrayList<>(urunTablosu.hepsiniAl());
        if (artanMi) {
            liste.sort(Comparator.comparingDouble(Urun::getFiyat));
        } else {
            liste.sort(Comparator.comparingDouble(Urun::getFiyat).reversed());
        }

        urunTablosuGoster(liste);
        bekle();
    }

    private void kategoriyeGoreFiltreleEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === KATEGORİYE GÖRE FİLTRELE ===" + Renk.SIFIRLA);
        String kat = stringOku("  Filtrelenecek Kategori Adı (örn: Elektronik): ").toLowerCase();

        List<Urun> sonuc = new ArrayList<>();
        for (Urun u : urunTablosu.hepsiniAl()) {
            if (u.getKategori().toLowerCase().contains(kat)) {
                sonuc.add(u);
            }
        }

        System.out.println();
        if (sonuc.isEmpty()) {
            uyari("'" + kat + "' kategorisine ait ürün bulunamadı.");
        } else {
            basari(sonuc.size() + " ürün bulundu:");
            urunTablosuGoster(sonuc);
        }
        bekle();
    }

    // =========================================================================
    // 5. RAPORLAR MENÜSÜ
    // =========================================================================

    private void raporlarMenusu() {
        boolean devam = true;
        while (devam) {
            temizle();
            altMenuBasligi("RAPORLAR & İSTATİSTİKLER");
            altMenuSatir("1", "Kritik Stok Uyarısı Raporu", "Acil tedarik gereken ürünler");
            altMenuSatir("2", "Depo Doluluk & Değer Özeti", "Depo bazlı envanter tutarı");
            altMenuSatir("3", "Genel Sistem Envanter Özeti", "Toplam stok ve finansal veri");
            altMenuBitir();

            int secim = intOku("  Seçiminiz: ", 0, 3);
            verileriYukle();
            switch (secim) {
                case 1 -> kritikStokRaporuEkrani();
                case 2 -> depoDolulukRaporuEkrani();
                case 3 -> genelEnvanterOzetiEkrani();
                case 0 -> devam = false;
            }
        }
    }

    private void kritikStokRaporuEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_SARI + "  === ⚠ KRİTİK SEVİYEDEKİ ÜRÜNLER RAPORU ===" + Renk.SIFIRLA);
        System.out.println(Renk.SILIK + "  Stok miktarı kritik seviyenin altında veya eşit olan ürünler:" + Renk.SIFIRLA);
        System.out.println();

        List<Urun> kritikUrunler = new ArrayList<>();
        for (Urun u : urunTablosu.hepsiniAl()) {
            if (u.isKritikSeviyede()) {
                kritikUrunler.add(u);
            }
        }

        if (kritikUrunler.isEmpty()) {
            basari("Harika! Kritik seviyede hiçbir ürün bulunmuyor. Tüm stoklar yeterli.");
        } else {
            urunTablosuGoster(kritikUrunler);
            System.out.println();
            uyari("Bu ürünler için acil stok tedariği önerilmektedir!");
        }
        bekle();
    }

    private void depoDolulukRaporuEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === DEPO BAZLI STOK & DEĞER ANALİZİ ===" + Renk.SIFIRLA);
        System.out.println();

        System.out.println("  ┌──────┬────────────────────────┬──────────┬──────────────┬──────────────┬─────────────┐");
        System.out.println("  │ ID   │ Depo Adı               │ Kapasite │ Ürün Adedi   │ Toplam Stok  │ Toplam Değer│");
        System.out.println("  ├──────┼────────────────────────┼──────────┼──────────────┼──────────────┼─────────────┤");

        for (Depo d : depolar) {
            int urunCesidi = 0;
            int toplamAdet = 0;
            double toplamDeger = 0;

            for (Urun u : urunTablosu.hepsiniAl()) {
                if (u.getDepoAdedi(d.getId()) > 0) {
                    urunCesidi++;
                    toplamAdet += u.getDepoAdedi(d.getId());
                    toplamDeger += (u.getFiyat() * u.getDepoAdedi(d.getId()));
                }
            }

            System.out.printf("  │ %-4d │ %-22s │ %-8d │ %-12d │ %-12d │ %10.2f ₺│%n",
                    d.getId(), d.getAd(), d.getKapasite(), urunCesidi, toplamAdet, toplamDeger);
        }
        System.out.println("  └──────┴────────────────────────┴──────────┴──────────────┴──────────────┴─────────────┘");
        bekle();
    }

    private void genelEnvanterOzetiEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === GENEL SİSTEM ENVANTER ÖZETİ ===" + Renk.SIFIRLA);
        System.out.println();

        List<Urun> tumUrunler = urunTablosu.hepsiniAl();
        int toplamCesit = tumUrunler.size();
        int toplamAdet = 0;
        double toplamDeger = 0.0;
        int kritikSayisi = 0;

        for (Urun u : tumUrunler) {
            toplamAdet += u.getAdet();
            toplamDeger += (u.getFiyat() * u.getAdet());
            if (u.isKritikSeviyede()) {
                kritikSayisi++;
            }
        }

        System.out.println(Renk.PARLAK_CYAN + "  ┌──────────────────────────────────────────────┐" + Renk.SIFIRLA);
        System.out.printf("  │  Toplam Kayıtlı Depo      : %-16d │%n", depolar.size());
        System.out.printf("  │  Toplam Ürün Çeşidi       : %-16d │%n", toplamCesit);
        System.out.printf("  │  Toplam Stok Adedi        : %-16d │%n", toplamAdet);
        System.out.printf("  │  Toplam Envanter Değeri   : %-14.2f ₺ │%n", toplamDeger);
        System.out.printf("  │  Kritik Seviyedeki Ürünler: " + (kritikSayisi > 0 ? Renk.PARLAK_SARI : Renk.PARLAK_YESIL) + "%-16d" + Renk.SIFIRLA + " │%n", kritikSayisi);
        System.out.printf("  │  Hash Table Eleman Sayısı : %-16d │%n", urunTablosu.boyut());
        System.out.println(Renk.PARLAK_CYAN + "  └──────────────────────────────────────────────┘" + Renk.SIFIRLA);

        bekle();
    }

    // =========================================================================
    // 6. WEB SUNUCUSU BAŞLATMA
    // =========================================================================

    private void webSunucusunuBaslatEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === 🌐 WEB ARAYÜZÜ SUNUCUSU ===" + Renk.SIFIRLA);
        System.out.println();
        bilgi("DataWatchers Web Sunucusu arka planda hazırlanıyor...");

        try {
            new Thread(() -> {
                try {
                    web.Sunucu sunucu = new web.Sunucu();
                    sunucu.baslat();
                } catch (Exception ignored) {
                }
            }).start();

            Thread.sleep(600);
            basari("Web Sunucusu aktif edildi!");
            System.out.println();
            System.out.println("  " + Renk.PARLAK_BEYAZ + "👉 Tarayıcınızdan şu adresi açınız: " + Renk.PARLAK_CYAN + "http://localhost:8080" + Renk.SIFIRLA);
            System.out.println();

            try {
                if (java.awt.Desktop.isDesktopSupported() && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.BROWSE)) {
                    java.awt.Desktop.getDesktop().browse(new java.net.URI("http://localhost:8080"));
                    bilgi("Tarayıcınız otomatik olarak açılıyor...");
                }
            } catch (Exception ignored) {
            }
        } catch (Exception e) {
            hata("Sunucu başlatılırken hata: " + e.getMessage());
        }
        bekle();
    }

    // =========================================================================
    // Tablo Çıktıları
    // =========================================================================

    private void urunTablosuGoster(List<Urun> liste) {
        if (liste == null || liste.isEmpty()) {
            uyari("Listelenecek ürün bulunmuyor.");
            return;
        }

        System.out.println();
        System.out.println("  ┌──────┬──────────────────────┬────────────────┬──────────────┬────────┬────────┬──────────────────────┬──────────────┐");
        System.out.println("  │ ID   │ Ürün Adı             │ Kategori       │ Fiyat (₺)    │ Adet   │ Kritik │ Depo Dağılımı        │ Durum        │");
        System.out.println("  ├──────┼──────────────────────┼────────────────┼──────────────┼────────┼────────┼──────────────────────┼──────────────┤");

        int toplamAdet = 0;
        int kritikSayisi = 0;

        for (Urun u : liste) {
            toplamAdet += u.getAdet();
            boolean kritik = u.isKritikSeviyede();
            if (kritik) kritikSayisi++;

            String durum = kritik
                    ? (Renk.PARLAK_SARI + "⚠ Kritik   " + Renk.SIFIRLA)
                    : (Renk.PARLAK_YESIL + "✓ Normal   " + Renk.SIFIRLA);

            System.out.printf("  │ %-4d │ %-20s │ %-14s │ %12.2f │ %-6d │ %-6d │ %-20s │ %s │%n",
                    u.getId(),
                    kirp(u.getAd(), 20),
                    kirp(u.getKategori(), 14),
                    u.getFiyat(),
                    u.getAdet(),
                    u.getKritikSeviye(),
                    kirp(depoStokDagilimi(u), 20),
                    durum);
        }

        System.out.println("  └──────┴──────────────────────┴────────────────┴──────────────┴────────┴────────┴──────────────────────┴──────────────┘");
        System.out.println("   " + Renk.SILIK + "Toplam:" + Renk.SIFIRLA + " " + Renk.PARLAK_BEYAZ + liste.size() + " ürün" + Renk.SIFIRLA +
                "  │  " + Renk.SILIK + "Toplam Stok:" + Renk.SIFIRLA + " " + Renk.PARLAK_BEYAZ + toplamAdet + " adet" + Renk.SIFIRLA +
                (kritikSayisi > 0 ? ("  │  " + Renk.PARLAK_SARI + "⚠ " + kritikSayisi + " kritik stok" + Renk.SIFIRLA) : ""));
        System.out.println();
    }

    private void tekUrunKartiGoster(Urun u) {
        System.out.println();
        System.out.println(Renk.PARLAK_CYAN + "  ┌─ ÜRÜN DETAYI ────────────────────────────────┐" + Renk.SIFIRLA);
        System.out.printf("  │  ID            : %-26d  │%n", u.getId());
        System.out.printf("  │  Ürün Adı      : %-26s  │%n", kirp(u.getAd(), 26));
        System.out.printf("  │  Kategori      : %-26s  │%n", kirp(u.getKategori(), 26));
        System.out.printf("  │  Fiyat         : %-24.2f ₺ │%n", u.getFiyat());
        System.out.printf("  │  Stok Adedi    : %-26d  │%n", u.getAdet());
        System.out.printf("  │  Kritik Seviye : %-26d  │%n", u.getKritikSeviye());
        System.out.printf("  │  Depo Dağılımı : %-26s  │%n", kirp(depoStokDagilimi(u), 26));
        System.out.println("  │  Durum         : " + (u.isKritikSeviyede() ? (Renk.PARLAK_SARI + "⚠ KRİTİK SEVİYE           " + Renk.SIFIRLA) : (Renk.PARLAK_YESIL + "✓ YETERLİ STOK            " + Renk.SIFIRLA)) + " │");
        System.out.println(Renk.PARLAK_CYAN + "  └──────────────────────────────────────────────┘" + Renk.SIFIRLA);
        System.out.println();
    }

    private void depoTablosuGoster(List<Depo> liste) {
        if (liste == null || liste.isEmpty()) {
            uyari("Listelenecek depo bulunamadı.");
            return;
        }

        System.out.println();
        System.out.println("  ┌──────┬────────────────────────┬──────────────┬────────────────────────┐");
        System.out.println("  │ ID   │ Depo Adı               │ Kapasite     │ Konum                  │");
        System.out.println("  ├──────┼────────────────────────┼──────────────┼────────────────────────┤");
        for (Depo d : liste) {
            System.out.printf("  │ %-4d │ %-22s │ %-12d │ %-22s │%n",
                    d.getId(), kirp(d.getAd(), 22), d.getKapasite(), kirp(d.getKonum(), 22));
        }
        System.out.println("  └──────┴────────────────────────┴──────────────┴────────────────────────┘");
        System.out.println();
    }

    private void depoListesiOzetGoster() {
        System.out.print(Renk.SILIK + "  Mevcut Depolar: " + Renk.SIFIRLA);
        for (Depo d : depolar) {
            System.out.print("[" + d.getId() + ": " + d.getAd() + "] ");
        }
        System.out.println();
    }

    private String depoStokDagilimi(Urun urun) {
        if (urun.getDepoStoklari().isEmpty()) {
            return "Stok yok";
        }
        StringBuilder dagilim = new StringBuilder();
        for (var stok : urun.getDepoStoklari().entrySet()) {
            if (dagilim.length() > 0) {
                dagilim.append(", ");
            }
            dagilim.append(stok.getKey()).append(':').append(stok.getValue());
        }
        return dagilim.toString();
    }

    private void stokHareketiTablosuGoster(List<StokHareketi> liste) {
        if (liste == null || liste.isEmpty()) {
            uyari("Henüz kaydedilmiş bir stok hareketi bulunmuyor.");
            return;
        }

        System.out.println();
        System.out.println("  ┌──────────┬──────────┬────────┬─────────────────────┬──────────────┬──────────────┐");
        System.out.println("  │ Ürün ID  │ Tür      │ Miktar │ Tarih               │ Kaynak Depo  │ Hedef Depo   │");
        System.out.println("  ├──────────┼──────────┼────────┼─────────────────────┼──────────────┼──────────────┤");
        for (StokHareketi sh : liste) {
            String renkliTur = switch (sh.getTur()) {
                case StokHareketi.TUR_GIRIS -> Renk.PARLAK_YESIL + "GİRİŞ   " + Renk.SIFIRLA;
                case StokHareketi.TUR_CIKIS -> Renk.PARLAK_KIRMIZI + "ÇIKIŞ   " + Renk.SIFIRLA;
                case StokHareketi.TUR_TRANSFER -> Renk.PARLAK_CYAN + "TRANSFER" + Renk.SIFIRLA;
                default -> sh.getTur();
            };

            System.out.printf("  │ %-8d │ %s │ %-6d │ %-19s │ Depo %-7d │ Depo %-7d │%n",
                    sh.getUrunId(), renkliTur, sh.getMiktar(), sh.getTarih(), sh.getKaynakDepoId(), sh.getHedefDepoId());
        }
        System.out.println("  └──────────┴──────────┴────────┴─────────────────────┴──────────────┴──────────────┘");
        System.out.println();
    }

    // =========================================================================
    // Kullanıcı Giriş & Yardımcı Metotlar
    // =========================================================================

    private int intOku(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String giris = scanner.nextLine().trim();
            try {
                int sayi = Integer.parseInt(giris);
                if (sayi >= min && sayi <= max) {
                    return sayi;
                }
                hata("Lütfen " + min + " ile " + max + " arasında bir değer giriniz.");
            } catch (NumberFormatException e) {
                hata("Geçerli bir tamsayı giriniz!");
            }
        }
    }

    private int intIstegeBagliOku(String prompt, int varsayilan) {
        System.out.print(prompt);
        String giris = scanner.nextLine().trim();
        if (giris.isEmpty()) {
            return varsayilan;
        }
        try {
            return Integer.parseInt(giris);
        } catch (NumberFormatException e) {
            uyari("Geçersiz giriş yapıldı, mevcut değer (" + varsayilan + ") korundu.");
            return varsayilan;
        }
    }

    private double doubleOku(String prompt, double min) {
        while (true) {
            System.out.print(prompt);
            String giris = scanner.nextLine().trim().replace(',', '.');
            try {
                double sayi = Double.parseDouble(giris);
                if (sayi >= min) {
                    return sayi;
                }
                hata("Değer en az " + min + " olmalıdır.");
            } catch (NumberFormatException e) {
                hata("Geçerli bir sayı giriniz!");
            }
        }
    }

    private double doubleIstegeBagliOku(String prompt, double varsayilan) {
        System.out.print(prompt);
        String giris = scanner.nextLine().trim().replace(',', '.');
        if (giris.isEmpty()) {
            return varsayilan;
        }
        try {
            return Double.parseDouble(giris);
        } catch (NumberFormatException e) {
            uyari("Geçersiz giriş yapıldı, mevcut değer (" + varsayilan + ") korundu.");
            return varsayilan;
        }
    }

    private String stringOku(String prompt) {
        while (true) {
            System.out.print(prompt);
            String giris = scanner.nextLine().trim();
            if (!giris.isEmpty()) {
                return giris;
            }
            hata("Bu alan boş bırakılamaz!");
        }
    }

    private String stringIstegeBagliOku(String prompt, String varsayilan) {
        System.out.print(prompt);
        String giris = scanner.nextLine().trim();
        return giris.isEmpty() ? varsayilan : giris;
    }

    private void temizle() {
        System.out.print("\u001B[H\u001B[2J");
        System.out.flush();
    }

    private void bekle() {
        System.out.println();
        System.out.print(Renk.SILIK + "  Devam etmek için [Enter] tuşuna basınız..." + Renk.SIFIRLA);
        scanner.nextLine();
    }

    private void basari(String mesaj) {
        System.out.println("  " + Renk.PARLAK_YESIL + "✓  " + mesaj + Renk.SIFIRLA);
    }

    private void uyari(String mesaj) {
        System.out.println("  " + Renk.PARLAK_SARI + "⚠  " + mesaj + Renk.SIFIRLA);
    }

    private void hata(String mesaj) {
        System.out.println("  " + Renk.PARLAK_KIRMIZI + "✗  " + mesaj + Renk.SIFIRLA);
    }

    private void bilgi(String mesaj) {
        System.out.println("  " + Renk.CYAN + "ℹ  " + mesaj + Renk.SIFIRLA);
    }

    private String kirp(String metin, int uzunluk) {
        if (metin == null) return "";
        if (metin.length() <= uzunluk) return metin;
        return metin.substring(0, uzunluk - 1) + "…";
    }

    private void cikisEkrani() {
        System.out.println(Renk.PARLAK_CYAN + "  ╔══════════════════════════════════════════════════════════════════╗" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  ║" + Renk.PARLAK_YESIL + "   Veriler başarıyla CSV dosyalarına kaydedildi.                  " + Renk.PARLAK_CYAN + "║" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  ║" + Renk.PARLAK_BEYAZ + "   DataWatchers sistemini kullandığınız için teşekkürler!         " + Renk.PARLAK_CYAN + "║" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  ╚══════════════════════════════════════════════════════════════════╝" + Renk.SIFIRLA);
        System.out.println();
    }
}
