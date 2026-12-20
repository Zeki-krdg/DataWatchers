package main;

import arama.AVL;
import arama.BST;
import arama.Siralama;
import depo.DepoYonetimi;
import depo.Graf;
import islem.Heap;
import model.Depo;
import model.StokHareketi;
import model.Urun;
import veri.DosyaYoneticisi;
import veri.HashTable;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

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
    private BST<Urun> urunBST;
    private AVL urunAVL;
    private Heap kritikHeap;
    private DepoYonetimi depoYonetimi;
    private Graf depoGrafi;
    private final islem.Stack<StokHareketi> geriAlYigini;
    private final islem.Queue<StokHareketi> siparisKuyrugu;

    public Menu() {
        this.scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        this.urunTablosu = new HashTable();
        this.depolar = new ArrayList<>();
        this.stokHareketleri = new ArrayList<>();
        this.geriAlYigini = new islem.Stack<>();
        this.siparisKuyrugu = new islem.Queue<>();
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
        urunBST = new BST<>();
        urunAVL = new AVL();
        kritikHeap = new Heap();
        int toplamUrunStoku = 0;
        for (Urun u : yuklenenUrunler) {
            urunTablosu.ekle(u.getId(), u);
            urunBST.ekle(u.getAd(), u);
            try {
                urunAVL.ekleFiyatla(u.getAd(), u.getFiyat(), u.getAdet());
            } catch (IllegalArgumentException ignored) {
            }
            kritikHeap.ekle(u);
            toplamUrunStoku += u.getAdet();
        }

        depolar.clear();
        depolar.addAll(DosyaYoneticisi.depolariYukle(DOSYA_DEPOLAR));

        depoYonetimi = new DepoYonetimi();
        int toplamKapasite = 0;
        for (Depo d : depolar) {
            depoYonetimi.depoEkle(d);
            toplamKapasite += d.getKapasite();
        }
        int yuklemeKapasitesi = Math.max(toplamKapasite, toplamUrunStoku);
        for (Urun u : yuklenenUrunler) {
            depoYonetimi.ilacEkle(u, yuklemeKapasitesi);
        }

        depoGrafi = depoAginiKur(depolar.size());

        stokHareketleri.clear();
        stokHareketleri.addAll(DosyaYoneticisi.hareketleriYukle(DOSYA_HAREKETLER));
    }

    private Graf depoAginiKur(int depoSayisi) {
        Graf g = new Graf(depoSayisi);
        for (int i = 0; i < depoSayisi - 1; i++) {
            g.yolEkle(i, i + 1);
        }
        if (depoSayisi >= 3) {
            g.yolEkle(0, 2);
        }
        if (depoSayisi >= 5) {
            g.yolEkle(1, 3);
            g.yolEkle(2, 4);
        }
        if (depoSayisi >= 6) {
            g.yolEkle(2, 5);
        }
        return g;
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
        System.out.println(Renk.PARLAK_CYAN + "  ║" + Renk.PARLAK_BEYAZ + "              🏥 EczaDepo Pro  (DataWatchers)                     " + Renk.PARLAK_CYAN + "║" + Renk.SIFIRLA);
        System.out.println(Renk.PARLAK_CYAN + "  ║" + Renk.CYAN + "          Ecza Deposu İlaç & Stok Yönetim Sistemi                 " + Renk.PARLAK_CYAN + "║" + Renk.SIFIRLA);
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

        String ad = csvTemizle(stringOku("  Ürün Adı: "));
        String kategori = csvTemizle(stringOku("  Kategori: "));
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
        if (!kapasiteUygunMu(depoId, adet)) {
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

        String yeniAd = csvTemizle(stringIstegeBagliOku("  Yeni Ad [" + urun.getAd() + "]: ", urun.getAd()));
        String yeniKat = csvTemizle(stringIstegeBagliOku("  Yeni Kategori [" + urun.getKategori() + "]: ", urun.getKategori()));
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
        if (yeniAdet > mevcutDepoAdedi && !kapasiteUygunMu(yeniDepo, yeniAdet - mevcutDepoAdedi)) {
            bekle();
            return;
        }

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
            altMenuSatir("1", "Stok Girişi Yap", "Depoya ilaç ekleme");
            altMenuSatir("2", "Stok Çıkışı Yap", "Depodan ilaç düşme");
            altMenuSatir("3", "Depolar Arası Transfer", "Bir depodan diğerine aktarma");
            altMenuSatir("4", "Hareket Geçmişini Listele", "Tüm geçmiş stok hareketleri");
            altMenuSatir("5", "Son İşlemi Geri Al", "Stack (LIFO) Undo (" + geriAlYigini.boyut() + ")");
            altMenuSatir("6", "Sipariş Kuyruğu (FIFO)", "Queue Ekle/İşle (" + siparisKuyrugu.boyut() + ")");
            altMenuBitir();

            int secim = intOku("  Seçiminiz: ", 0, 6);
            verileriYukle();
            switch (secim) {
                case 1 -> stokGirisEkrani();
                case 2 -> stokCikisEkrani();
                case 3 -> stokTransferEkrani();
                case 4 -> stokHareketleriListeleEkrani();
                case 5 -> sonStokIsleminiGeriAlEkrani();
                case 6 -> siparisKuyruguEkrani();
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
        if (!kapasiteUygunMu(kaynakDepo, miktar)) {
            bekle();
            return;
        }

        urun.setDepoStok(kaynakDepo, mevcutStok + miktar);
        urunTablosu.ekle(id, urun);

        StokHareketi sh = new StokHareketi(id, StokHareketi.TUR_GIRIS, miktar, kaynakDepo, kaynakDepo);
        stokHareketleri.add(sh);
        geriAlYigini.push(sh);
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
        geriAlYigini.push(sh);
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
        if (!kapasiteUygunMu(hedefDepoId, miktar)) {
            bekle();
            return;
        }
        urun.transferEt(kaynakDepo, hedefDepoId, miktar);
        urunTablosu.ekle(id, urun);

        StokHareketi sh = new StokHareketi(id, StokHareketi.TUR_TRANSFER, miktar, kaynakDepo, hedefDepoId);
        stokHareketleri.add(sh);
        geriAlYigini.push(sh);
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

    private void sonStokIsleminiGeriAlEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === SON STOK İŞLEMİNİ GERİ AL (STACK LIFO) ===" + Renk.SIFIRLA);
        if (geriAlYigini.isEmpty()) {
            uyari("Geri alınacak stok işlemi bulunmuyor (Stack boş).");
            bekle();
            return;
        }
        StokHareketi son = geriAlYigini.peek();
        Urun urun = urunTablosu.bul(son.getUrunId());
        if (urun == null) {
            geriAlYigini.pop();
            hata("İlgili ürün artık sistemde bulunmadığı için kayıt yığından temizlendi.");
            bekle();
            return;
        }
        try {
            if (StokHareketi.TUR_GIRIS.equalsIgnoreCase(son.getTur())) {
                int mevcut = urun.getDepoAdedi(son.getKaynakDepoId());
                if (mevcut < son.getMiktar()) {
                    throw new IllegalArgumentException("Geri alma için kaynak depoda yeterli stok yok.");
                }
                urun.setDepoStok(son.getKaynakDepoId(), mevcut - son.getMiktar());
            } else if (StokHareketi.TUR_CIKIS.equalsIgnoreCase(son.getTur())) {
                urun.setDepoStok(son.getKaynakDepoId(), urun.getDepoAdedi(son.getKaynakDepoId()) + son.getMiktar());
            } else if (StokHareketi.TUR_TRANSFER.equalsIgnoreCase(son.getTur())) {
                urun.transferEt(son.getHedefDepoId(), son.getKaynakDepoId(), son.getMiktar());
            }
            geriAlYigini.pop();
            urunTablosu.ekle(urun.getId(), urun);
            for (int i = stokHareketleri.size() - 1; i >= 0; i--) {
                StokHareketi h = stokHareketleri.get(i);
                if (h.getUrunId() == son.getUrunId() && h.getTur().equals(son.getTur())
                        && h.getMiktar() == son.getMiktar() && h.getTarih().equals(son.getTarih())) {
                    stokHareketleri.remove(i);
                    break;
                }
            }
            verileriKaydet();
            basari("Son " + son.getTur() + " işlemi (" + son.getMiktar() + " adet) Stack ile geri alındı.");
        } catch (Exception e) {
            hata("Geri alma başarısız: " + e.getMessage());
        }
        bekle();
    }

    private void siparisKuyruguEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === SİPARİŞ KUYRUĞU (QUEUE FIFO) ===" + Renk.SIFIRLA);
        List<StokHareketi> bekleyen = siparisKuyrugu.hepsiniListele();
        if (bekleyen.isEmpty()) {
            bilgi("Kuyrukta bekleyen sipariş yok.");
        } else {
            stokHareketiTablosuGoster(bekleyen);
        }
        System.out.println();
        System.out.println("  [1] Kuyruğa Yeni Çıkış Talebi Ekle (enqueue)   [2] Sıradaki Talebi İşle (dequeue)   [0] Geri");
        int s = intOku("  Seçiminiz: ", 0, 2);
        if (s == 1) {
            int id = intOku("  Ürün ID: ", 1, 999999);
            Urun u = urunTablosu.bul(id);
            if (u == null) {
                hata("Ürün bulunamadı.");
                bekle();
                return;
            }
            int depoId = intIstegeBagliOku("  Kaynak Depo ID [" + u.getDepoId() + "]: ", u.getDepoId());
            int miktar = intOku("  Talep Miktarı: ", 1, 1000000);
            siparisKuyrugu.enqueue(new StokHareketi(id, StokHareketi.TUR_CIKIS, miktar, depoId, depoId));
            basari("Talep FIFO kuyruğuna eklendi (Sıra: " + siparisKuyrugu.boyut() + ").");
            bekle();
        } else if (s == 2) {
            if (siparisKuyrugu.isEmpty()) {
                uyari("İşlenecek sipariş yok.");
                bekle();
                return;
            }
            StokHareketi talep = siparisKuyrugu.peek();
            Urun u = urunTablosu.bul(talep.getUrunId());
            if (u == null) {
                siparisKuyrugu.dequeue();
                hata("Ürün bulunamadığı için talep kuyruktan çıkarıldı.");
                bekle();
                return;
            }
            int mevcut = u.getDepoAdedi(talep.getKaynakDepoId());
            if (talep.getMiktar() > mevcut) {
                hata("Yetersiz stok! Mevcut: " + mevcut + ", Talep: " + talep.getMiktar());
                bekle();
                return;
            }
            u.setDepoStok(talep.getKaynakDepoId(), mevcut - talep.getMiktar());
            siparisKuyrugu.dequeue();
            urunTablosu.ekle(u.getId(), u);
            StokHareketi islenen = new StokHareketi(talep.getUrunId(), talep.getTur(), talep.getMiktar(), talep.getKaynakDepoId(), talep.getHedefDepoId());
            stokHareketleri.add(islenen);
            geriAlYigini.push(islenen);
            verileriKaydet();
            basari("Sıradaki sipariş (" + talep.getMiktar() + " adet) Queue'dan işlendi!");
            bekle();
        }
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
            altMenuSatir("4", "En Kısa Transfer Rotası", "Graf BFS ile aktarma yolu");
            altMenuSatir("5", "Depo Sil", "Boş depoyu sistemden kaldır");
            altMenuBitir();

            int secim = intOku("  Seçiminiz: ", 0, 5);
            verileriYukle();
            switch (secim) {
                case 1 -> depolariListeleEkrani();
                case 2 -> depoEkleEkrani();
                case 3 -> depodakiUrunleriGorEkrani();
                case 4 -> depoRotaBulEkrani();
                case 5 -> depoSilEkrani();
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

        String ad = csvTemizle(stringOku("  Depo Adı: "));
        int kapasite = intOku("  Depo Kapasitesi (adet): ", 1, 1000000);
        String konum = csvTemizle(stringOku("  Konum (Şehir/Bölge): "));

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

    private void depoRotaBulEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === EN KISA DEPO TRANSFER ROTASI (GRAF BFS) ===" + Renk.SIFIRLA);
        depoListesiOzetGoster();
        int kaynakId = intOku("  Kaynak Depo ID: ", 1, 9999);
        int hedefId = intOku("  Hedef Depo ID: ", 1, 9999);
        int kIdx = -1, hIdx = -1;
        for (int i = 0; i < depolar.size(); i++) {
            if (depolar.get(i).getId() == kaynakId) kIdx = i;
            if (depolar.get(i).getId() == hedefId) hIdx = i;
        }
        if (kIdx == -1 || hIdx == -1) {
            hata("Geçersiz depo ID.");
            bekle();
            return;
        }
        int adim = depoGrafi.enKisaYolBFS(kIdx, hIdx);
        List<Integer> rota = depoGrafi.enKisaRotaBFS(kIdx, hIdx);
        if (adim < 0 || rota.isEmpty()) {
            uyari("İki depo arasında bağlantı bulunamadı.");
        } else {
            StringBuilder yol = new StringBuilder();
            for (int i = 0; i < rota.size(); i++) {
                Depo d = depolar.get(rota.get(i));
                if (i > 0) yol.append(" → ");
                yol.append(d.getAd()).append(" (#").append(d.getId()).append(")");
            }
            basari("En Kısa Rota (" + adim + " aktarma): " + yol);
        }
        bekle();
    }

    private void depoSilEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === DEPO SİL ===" + Renk.SIFIRLA);
        depoListesiOzetGoster();
        int depoId = intOku("  Silinecek Depo ID (iptal için 0): ", 0, 9999);
        if (depoId == 0) return;

        int depoStok = 0;
        for (Urun u : urunTablosu.hepsiniAl()) {
            depoStok += u.getDepoAdedi(depoId);
        }
        if (depoStok > 0) {
            hata("Bu depoda hâlâ " + depoStok + " adet stok var! Önce başka depoya transfer edin.");
            bekle();
            return;
        }
        boolean silindi = depoYonetimi.depoSil(depoId) & depolar.removeIf(d -> d.getId() == depoId);
        if (silindi) {
            verileriKaydet();
            basari("Depo #" + depoId + " başarıyla silindi.");
        } else {
            hata("Depo bulunamadı.");
        }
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
            altMenuSatir("2", "Ada Göre Arama", "BST Ağacı + İçeren Arama");
            altMenuSatir("3", "Fiyata Göre Sırala (Artan)", "Merge Sort (arama.Siralama)");
            altMenuSatir("4", "Fiyata Göre Sırala (Azalan)", "Merge Sort (arama.Siralama)");
            altMenuSatir("5", "Kategoriye Göre Filtrele", "Kategori bazlı filtreleme");
            altMenuSatir("6", "Fiyat Aralığı Ara (AVL)", "Dengeli AVL Ağacı O(log n)");
            altMenuBitir();

            int secim = intOku("  Seçiminiz: ", 0, 6);
            verileriYukle();
            switch (secim) {
                case 1 -> urunSorgulaEkrani();
                case 2 -> adaGoreAramaEkrani();
                case 3 -> fiyataGoreSiralaEkrani(true);
                case 4 -> fiyataGoreSiralaEkrani(false);
                case 5 -> kategoriyeGoreFiltreleEkrani();
                case 6 -> fiyatAraligiAvlEkrani();
                case 0 -> devam = false;
            }
        }
    }

    private void adaGoreAramaEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === ADA GÖRE ÜRÜN ARAMA (BST AĞACI) ===" + Renk.SIFIRLA);
        String aranan = stringOku("  Aranacak ilaç adı veya kelime: ");

        List<Urun> bulunanlar = urunBST.araHepsi(aranan);
        if (!bulunanlar.isEmpty()) {
            basari("BST Ağacında O(log n) tam eşleşme ile " + bulunanlar.size() + " ilaç bulundu:");
            urunTablosuGoster(bulunanlar);
        } else {
            String kucuk = aranan.toLowerCase();
            List<Urun> kismi = new ArrayList<>();
            for (Urun u : urunBST.siraliListele()) {
                if (u.getAd().toLowerCase().contains(kucuk)) {
                    kismi.add(u);
                }
            }
            if (kismi.isEmpty()) {
                uyari("'" + aranan + "' ifadesini içeren hiçbir ilaç bulunamadı.");
            } else {
                basari("BST sıralı taramada " + kismi.size() + " kısmi eşleşme bulundu:");
                urunTablosuGoster(kismi);
            }
        }
        bekle();
    }

    private void fiyataGoreSiralaEkrani(boolean artanMi) {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === MERGE SORT İLE FİYATA GÖRE SIRALAMA (" +
                (artanMi ? "ARTAN" : "AZALAN") + ") ===" + Renk.SIFIRLA);

        List<Urun> tum = urunTablosu.hepsiniAl();
        Urun[] dizi = tum.toArray(new Urun[0]);
        Siralama.sirala(dizi);
        List<Urun> liste = new ArrayList<>(Arrays.asList(dizi));
        if (!artanMi) {
            Collections.reverse(liste);
        }

        urunTablosuGoster(liste);
        bekle();
    }

    private void kategoriyeGoreFiltreleEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === KATEGORİYE GÖRE FİLTRELE ===" + Renk.SIFIRLA);
        String kat = stringOku("  Filtrelenecek İlaç Kategorisi (örn: Antibiyotik, Ağrı Kesici): ").toLowerCase();

        List<Urun> sonuc = new ArrayList<>();
        for (Urun u : urunTablosu.hepsiniAl()) {
            if (u.getKategori().toLowerCase().contains(kat)) {
                sonuc.add(u);
            }
        }

        System.out.println();
        if (sonuc.isEmpty()) {
            uyari("'" + kat + "' kategorisine ait ilaç bulunamadı.");
        } else {
            basari(sonuc.size() + " ilaç bulundu:");
            urunTablosuGoster(sonuc);
        }
        bekle();
    }

    private void fiyatAraligiAvlEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === FİYAT ARALIĞI ARAMA (AVL AĞACI) ===" + Renk.SIFIRLA);
        double min = doubleOku("  Minimum Fiyat (₺): ", 0.0);
        double max = doubleOku("  Maksimum Fiyat (₺): ", min);

        List<AVL.UrunBilgisi> aralik = urunAVL.fiyatAraligiAra(min, max);
        List<Urun> eslesen = new ArrayList<>();
        Set<Integer> eklenenIdler = new HashSet<>();
        for (AVL.UrunBilgisi b : aralik) {
            for (Urun u : urunBST.araHepsi(b.getAd())) {
                if (Double.compare(u.getFiyat(), b.getFiyat()) == 0 && eklenenIdler.add(u.getId())) {
                    eslesen.add(u);
                }
            }
        }
        if (eslesen.isEmpty()) {
            uyari(min + " ₺ - " + max + " ₺ aralığında ilaç bulunamadı.");
        } else {
            basari("AVL Ağacı budamalı aramada " + eslesen.size() + " ilaç bulundu:");
            urunTablosuGoster(eslesen);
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
        System.out.println(Renk.PARLAK_SARI + "  === ⚠ KRİTİK SEVİYEDEKİ İLAÇLAR (MİN-HEAP ÖNCELİK SIRASI) ===" + Renk.SIFIRLA);
        System.out.println(Renk.SILIK + "  Min-Heap (islem.Heap) ile en düşük stoktan başlayarak listelenir:" + Renk.SIFIRLA);
        System.out.println();

        List<Urun> kritikUrunler = new ArrayList<>();
        for (Urun u : kritikHeap.siraliKopyaAl()) {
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

    private String csvTemizle(String metin) {
        if (metin == null) return "";
        return metin.replace(',', ' ').replace('\r', ' ').replace('\n', ' ').trim();
    }

    private boolean kapasiteUygunMu(int depoId, int eklenecekMiktar) {
        if (eklenecekMiktar <= 0) return true;
        Depo hedef = depolar.stream().filter(d -> d.getId() == depoId).findFirst().orElse(null);
        if (hedef == null) {
            hata("Depo bulunamadı.");
            return false;
        }
        int mevcutToplam = 0;
        for (Urun u : urunTablosu.hepsiniAl()) {
            mevcutToplam += u.getDepoAdedi(depoId);
        }
        if ((long) mevcutToplam + eklenecekMiktar > hedef.getKapasite()) {
            int bosAlan = Math.max(0, hedef.getKapasite() - mevcutToplam);
            hata("Kapasite aşıldı! " + hedef.getAd() + " kapasitesi: " + hedef.getKapasite()
                    + ", mevcut stok: " + mevcutToplam + ", boş alan: " + bosAlan + " adet.");
            return false;
        }
        return true;
    }

    private void webSunucusunuBaslatEkrani() {
        temizle();
        System.out.println(Renk.PARLAK_CYAN + "  === 🌐 WEB ARAYÜZÜ SUNUCUSU ===" + Renk.SIFIRLA);
        System.out.println();
        bilgi("EczaDepo Pro Web Sunucusu hazırlanıyor...");

        CountDownLatch hazir = new CountDownLatch(1);
        AtomicReference<Throwable> baslatmaHatasi = new AtomicReference<>();

        try {
            Thread sunucuThread = new Thread(() -> {
                try {
                    web.Sunucu sunucu = new web.Sunucu();
                    sunucu.baslat();
                } catch (Throwable t) {
                    baslatmaHatasi.set(t);
                } finally {
                    hazir.countDown();
                }
            });
            sunucuThread.start();

            boolean tamamlandi = hazir.await(5, TimeUnit.SECONDS);
            Throwable hataObj = baslatmaHatasi.get();
            if (!tamamlandi) {
                hata("Sunucu başlatma zaman aşımına uğradı.");
            } else if (hataObj != null) {
                hata("Sunucu başlatılamadı (Port 8080 zaten kullanımda olabilir): " + hataObj.getMessage());
            } else {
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
