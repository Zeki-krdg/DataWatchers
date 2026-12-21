package web;

import arama.AVL;
import arama.BST;
import arama.Siralama;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import depo.DepoYonetimi;
import depo.Graf;
import islem.Heap;
import model.Depo;
import model.Kullanici;
import model.StokHareketi;
import model.Urun;
import veri.DosyaYoneticisi;
import veri.HashTable;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * EczaDepo Pro — Ecza Deposu Stok & İlaç Yönetim Sunucusu.
 * Saf Java (com.sun.net.httpserver) kullanarak mevcut veri yapılarına ve model
 * sınıflarına dokunmadan REST API ve modern Web Arayüzü sunar.
 */
public class Sunucu {

    private static final int PORT = Integer.getInteger("datawatchers.port", 8080);
    private static final File PROJE_KOKU = kokDizinBul();
    private static final String DOSYA_URUNLER = new File(PROJE_KOKU, "data/urunler.csv").getPath();
    private static final String DOSYA_DEPOLAR = new File(PROJE_KOKU, "data/depolar.csv").getPath();
    private static final String DOSYA_HAREKETLER = new File(PROJE_KOKU, "data/stok_hareketleri.csv").getPath();
    private static final String DOSYA_KULLANICILAR = new File(PROJE_KOKU, "data/kullanicilar.csv").getPath();
    private static final String DOSYA_ILAC_DETAY = new File(PROJE_KOKU, "data/ilac_detaylari.csv").getPath();
    private static final String DOSYA_DEPO_DETAY = new File(PROJE_KOKU, "data/depo_detaylari.csv").getPath();
    private static final String DOSYA_HAREKET_DETAY = new File(PROJE_KOKU, "data/hareket_detaylari.csv").getPath();
    private static final String DOSYA_GERI_AL_YIGINI = new File(PROJE_KOKU, "data/geri_al_yigini.csv").getPath();
    private static final String DOSYA_SIPARIS_KUYRUGU = new File(PROJE_KOKU, "data/siparis_kuyrugu.csv").getPath();
    private static final String DOSYA_HTML = new File(PROJE_KOKU, "web/index.html").getPath();
    private static final String COOKIE_ADI = "dw_token";
    private static final SecureRandom TOKEN_URETICI = new SecureRandom();

    private static File kokDizinBul() {
        File cwd = new File(".").getAbsoluteFile();
        if (new File(cwd, "data").isDirectory() && new File(cwd, "web").isDirectory()) {
            return cwd;
        }
        try {
            File codeLocation = new File(Sunucu.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File dir = codeLocation.isFile() ? codeLocation.getParentFile() : codeLocation;
            for (int i = 0; i < 4 && dir != null; i++) {
                if (new File(dir, "data").isDirectory() && new File(dir, "web").isDirectory()) {
                    return dir;
                }
                dir = dir.getParentFile();
            }
        } catch (Exception ignored) {
        }
        return cwd;
    }

    private final HashTable urunTablosu;
    private final List<Depo> depolar;
    private final List<StokHareketi> stokHareketleri;
    private final Map<String, Kullanici> kullanicilar;
    private final Map<String, Kullanici> oturumlar;

    // Ekip veri yapıları (canlı bağlı — değiştirilmeden kullanılır)
    private BST<Urun> urunBST;
    private AVL urunAVL;
    private Heap kritikHeap;
    private DepoYonetimi depoYonetimi;
    private Graf depoGrafi;
    private final islem.Stack<StokHareketi> geriAlYigini;
    private final islem.Queue<StokHareketi> siparisKuyrugu;
    private final Map<StokHareketi, String> siparisHedefEczaneleri;

    // Model sınıflarına dokunmadan tutulan yardımcı ecza metadata katmanı
    private final Map<Integer, IlacDetay> ilacDetaylari;
    private final Map<Integer, DepoDetay> depoDetaylari;
    private final Map<String, String[]> hareketDetaylari; // key: tarih|urunId -> [islemYapan, hedefEczane]

    private static class IlacDetay {
        String barkod = "";
        String partiNo = "";
        String skt = ""; // YYYY-MM-DD
        String etkenMadde = "";
        String receteTuru = "NORMAL"; // NORMAL, KIRMIZI, YESIL, MOR, TURUNCU
        String rafKodu = "";
        boolean sogukZincir = false;
        boolean karantina = false;
    }

    private static class DepoDetay {
        double sicaklik = 20.0;
        String tip = "ODA"; // ODA (15-25°C) veya SOGUK (2-8°C)
    }

    public Sunucu() {
        this.urunTablosu = new HashTable();
        this.depolar = new ArrayList<>();
        this.stokHareketleri = new ArrayList<>();
        this.kullanicilar = new LinkedHashMap<>();
        this.oturumlar = new HashMap<>();
        this.geriAlYigini = new islem.Stack<>();
        this.siparisKuyrugu = new islem.Queue<>();
        this.siparisHedefEczaneleri = new IdentityHashMap<>();
        this.ilacDetaylari = new HashMap<>();
        this.depoDetaylari = new HashMap<>();
        this.hareketDetaylari = new HashMap<>();
        verileriYukle();
        kullanicilariYukle();
        yiginVeKuyrukYukle();
    }

    private synchronized void kullanicilariYukle() {
        kullanicilar.clear();
        for (Kullanici k : DosyaYoneticisi.kullanicilariYukle(DOSYA_KULLANICILAR)) {
            kullanicilar.put(k.getTcKimlik(), k);
        }
    }

    private synchronized void kullanicilariKaydet() {
        DosyaYoneticisi.kullanicilariKaydet(new ArrayList<>(kullanicilar.values()), DOSYA_KULLANICILAR);
    }

    private synchronized void verileriYukle() {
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

        // DepoYonetimi (Bağlı Liste) ve Graf (BFS) senkronizasyonu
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

        eczaDetaylariYukle();
    }

    private Graf depoAginiKur(int depoSayisi) {
        Graf g = new Graf(depoSayisi);
        for (int i = 0; i < depoSayisi - 1; i++) {
            g.yolEkle(i, i + 1);
        }
        // Bölge depoları arası gerçekçi hub/kısayol bağlantıları (BFS çoklu rota seçimi
        // için)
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

    private synchronized void yiginVeKuyrukYukle() {
        File yiginDosya = new File(DOSYA_GERI_AL_YIGINI);
        if (yiginDosya.exists()) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(yiginDosya), StandardCharsets.UTF_8))) {
                String satir;
                while ((satir = br.readLine()) != null) {
                    if (satir.trim().isEmpty() || satir.startsWith("urunId"))
                        continue;
                    StokHareketi sh = StokHareketi.fromCSV(satir);
                    if (sh != null) {
                        geriAlYigini.push(sh);
                    }
                }
            } catch (Exception ignored) {
            }
        }

        File kuyrukDosya = new File(DOSYA_SIPARIS_KUYRUGU);
        if (kuyrukDosya.exists()) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(kuyrukDosya), StandardCharsets.UTF_8))) {
                String satir;
                while ((satir = br.readLine()) != null) {
                    if (satir.trim().isEmpty() || satir.startsWith("urunId"))
                        continue;
                    String[] p = satir.split(",", -1);
                    if (p.length >= 6) {
                        StokHareketi sh = new StokHareketi(
                                Integer.parseInt(p[0].trim()),
                                p[1].trim(),
                                Integer.parseInt(p[2].trim()),
                                p[3].trim(),
                                Integer.parseInt(p[4].trim()),
                                Integer.parseInt(p[5].trim()));
                        siparisKuyrugu.enqueue(sh);
                        if (p.length >= 7 && !p[6].trim().isEmpty()) {
                            siparisHedefEczaneleri.put(sh, p[6].trim());
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
    }

    private synchronized void yiginVeKuyrukKaydet() {
        // Stack'i bozmadan alttan üste doğru kaydet
        List<StokHareketi> yiginTers = new ArrayList<>();
        while (!geriAlYigini.isEmpty()) {
            yiginTers.add(geriAlYigini.pop());
        }
        Collections.reverse(yiginTers);
        for (StokHareketi sh : yiginTers) {
            geriAlYigini.push(sh);
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(DOSYA_GERI_AL_YIGINI), StandardCharsets.UTF_8))) {
            bw.write("urunId,tur,miktar,tarih,kaynakDepoId,hedefDepoId");
            bw.newLine();
            for (StokHareketi sh : yiginTers) {
                bw.write(sh.toCSV());
                bw.newLine();
            }
        } catch (Exception ignored) {
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(DOSYA_SIPARIS_KUYRUGU), StandardCharsets.UTF_8))) {
            bw.write("urunId,tur,miktar,tarih,kaynakDepoId,hedefDepoId,hedefEczane");
            bw.newLine();
            for (StokHareketi sh : siparisKuyrugu.hepsiniListele()) {
                String ecz = csvTemizle(siparisHedefEczaneleri.getOrDefault(sh, ""));
                bw.write(sh.toCSV() + "," + ecz);
                bw.newLine();
            }
        } catch (Exception ignored) {
        }
    }

    private synchronized void verileriKaydet() {
        DosyaYoneticisi.urunleriKaydet(urunTablosu.hepsiniAl(), DOSYA_URUNLER);
        DosyaYoneticisi.depolariKaydet(depolar, DOSYA_DEPOLAR);
        DosyaYoneticisi.hareketleriKaydet(stokHareketleri, DOSYA_HAREKETLER);
        eczaDetaylariKaydet();
    }

    private synchronized void eczaDetaylariYukle() {
        ilacDetaylari.clear();
        File ilacDosya = new File(DOSYA_ILAC_DETAY);
        if (ilacDosya.exists()) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(ilacDosya), StandardCharsets.UTF_8))) {
                String satir;
                while ((satir = br.readLine()) != null) {
                    if (satir.trim().isEmpty() || satir.startsWith("urunId"))
                        continue;
                    String[] p = satir.split(",", -1);
                    if (p.length >= 9) {
                        int uid = Integer.parseInt(p[0].trim());
                        IlacDetay d = new IlacDetay();
                        d.barkod = p[1].trim();
                        d.partiNo = p[2].trim();
                        d.skt = p[3].trim();
                        d.etkenMadde = p[4].trim();
                        d.receteTuru = p[5].trim().isEmpty() ? "NORMAL" : p[5].trim();
                        d.rafKodu = p[6].trim();
                        d.sogukZincir = Boolean.parseBoolean(p[7].trim());
                        d.karantina = Boolean.parseBoolean(p[8].trim());
                        ilacDetaylari.put(uid, d);
                    }
                }
            } catch (Exception ignored) {
            }
        }

        depoDetaylari.clear();
        File depoDosya = new File(DOSYA_DEPO_DETAY);
        if (depoDosya.exists()) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(depoDosya), StandardCharsets.UTF_8))) {
                String satir;
                while ((satir = br.readLine()) != null) {
                    if (satir.trim().isEmpty() || satir.startsWith("depoId"))
                        continue;
                    String[] p = satir.split(",", -1);
                    if (p.length >= 3) {
                        int did = Integer.parseInt(p[0].trim());
                        DepoDetay dd = new DepoDetay();
                        dd.sicaklik = Double.parseDouble(p[1].trim());
                        dd.tip = p[2].trim().isEmpty() ? "ODA" : p[2].trim();
                        depoDetaylari.put(did, dd);
                    }
                }
            } catch (Exception ignored) {
            }
        }

        hareketDetaylari.clear();
        File hareketDosya = new File(DOSYA_HAREKET_DETAY);
        if (hareketDosya.exists()) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(hareketDosya), StandardCharsets.UTF_8))) {
                String satir;
                while ((satir = br.readLine()) != null) {
                    if (satir.trim().isEmpty() || satir.startsWith("tarih"))
                        continue;
                    String[] p = satir.split(",", -1);
                    if (p.length >= 4) {
                        hareketDetaylari.put(p[0].trim() + "|" + p[1].trim(),
                                new String[] { p[2].trim(), p[3].trim() });
                    }
                }
            } catch (Exception ignored) {
            }
        }
    }

    private synchronized void eczaDetaylariKaydet() {
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(DOSYA_ILAC_DETAY), StandardCharsets.UTF_8))) {
            bw.write("urunId,barkod,partiNo,skt,etkenMadde,receteTuru,rafKodu,sogukZincir,karantina");
            bw.newLine();
            for (Map.Entry<Integer, IlacDetay> e : ilacDetaylari.entrySet()) {
                IlacDetay d = e.getValue();
                bw.write(e.getKey() + "," + csvTemizle(d.barkod) + "," + csvTemizle(d.partiNo) + "," + csvTemizle(d.skt)
                        + ","
                        + csvTemizle(d.etkenMadde) + "," + csvTemizle(d.receteTuru) + "," + csvTemizle(d.rafKodu) + ","
                        + d.sogukZincir + "," + d.karantina);
                bw.newLine();
            }
        } catch (Exception ignored) {
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(DOSYA_DEPO_DETAY), StandardCharsets.UTF_8))) {
            bw.write("depoId,sicaklik,tip");
            bw.newLine();
            for (Map.Entry<Integer, DepoDetay> e : depoDetaylari.entrySet()) {
                DepoDetay dd = e.getValue();
                bw.write(String.format(Locale.US, "%d,%.1f,%s", e.getKey(), dd.sicaklik, csvTemizle(dd.tip)));
                bw.newLine();
            }
        } catch (Exception ignored) {
        }

        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(DOSYA_HAREKET_DETAY), StandardCharsets.UTF_8))) {
            bw.write("tarih,urunId,islemYapan,hedefEczane");
            bw.newLine();
            for (Map.Entry<String, String[]> e : hareketDetaylari.entrySet()) {
                String[] keyParts = e.getKey().split("\\|", 2);
                if (keyParts.length == 2) {
                    bw.write(keyParts[0] + "," + keyParts[1] + "," + csvTemizle(e.getValue()[0]) + ","
                            + csvTemizle(e.getValue()[1]));
                    bw.newLine();
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void baslat() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // Web Sayfası
        server.createContext("/", new StatikSayfaHandler());

        // Kimlik Doğrulama (Auth) Uç Noktaları
        server.createContext("/api/auth/kayit", new AuthKayitHandler());
        server.createContext("/api/auth/giris", new AuthGirisHandler());
        server.createContext("/api/auth/cikis", new AuthCikisHandler());
        server.createContext("/api/auth/me", new AuthMeHandler());

        // REST API Uç Noktaları
        server.createContext("/api/durum", new DurumHandler());
        server.createContext("/api/urunler", new UrunlerHandler());
        server.createContext("/api/depolar", new DepolarHandler());
        server.createContext("/api/stok-hareketi", new StokHareketiHandler());
        server.createContext("/api/hareketler", new HareketlerHandler());

        // Veri Yapıları Entegrasyon Uç Noktaları (Heap, BST, AVL, Siralama, Stack,
        // Queue, Graf)
        server.createContext("/api/kritik-stok", new KritikStokHeapHandler());
        server.createContext("/api/arama", new AramaAgacHandler());
        server.createContext("/api/stack-durum", new StackDurumHandler());
        server.createContext("/api/stok-geri-al", new StokGeriAlHandler());
        server.createContext("/api/siparisler/isle", new SiparisIsleHandler());
        server.createContext("/api/siparisler", new SiparisKuyrukHandler());
        server.createContext("/api/depo-rota", new DepoRotaGrafHandler());

        // Ecza Deposu Yapılandırma Uç Noktaları (Karantina/Recall & Soğuk Zincir
        // Sıcaklık)
        server.createContext("/api/karantina", new KarantinaHandler());
        server.createContext("/api/depo-detay", new DepoDetayHandler());

        server.setExecutor(java.util.concurrent.Executors.newSingleThreadExecutor());
        server.start();

        System.out.println("=========================================================");
        System.out.println("🏥 EczaDepo Pro — Ecza Deposu Stok Yönetim Sunucusu Başlatıldı!");
        System.out.println("👉 Tarayıcınızda açın: http://localhost:" + PORT);
        System.out.println("=========================================================");
    }

    public static void main(String[] args) {
        try {
            Sunucu sunucu = new Sunucu();
            sunucu.baslat();
        } catch (Exception e) {
            System.err.println("Sunucu başlatılamadı: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // =========================================================================
    // HTTP HANDLER SINIFLARI
    // =========================================================================

    /**
     * Ana HTML sayfasını sunar (web/index.html).
     */
    private class StatikSayfaHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            File htmlDosyasi = new File(DOSYA_HTML);
            if (!htmlDosyasi.exists()) {
                cevapGonder(exchange, 404, "text/plain; charset=UTF-8", "web/index.html bulunamadı!");
                return;
            }

            byte[] icerik = java.nio.file.Files.readAllBytes(htmlDosyasi.toPath());
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.getResponseHeaders().set("Cache-Control", "no-store, no-cache, must-revalidate");
            exchange.getResponseHeaders().set("Pragma", "no-cache");
            corsEkle(exchange);
            exchange.sendResponseHeaders(200, icerik.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(icerik);
            }
        }
    }

    /**
     * Genel özet istatistiklerini döner.
     */
    private class DurumHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;

            verileriYukle();

            List<Urun> tumUrunler = urunTablosu.hepsiniAl();
            int toplamCesit = tumUrunler.size();
            int toplamAdet = 0;
            double toplamDeger = 0.0;
            int kritikSayisi = 0;
            int miadYaklasan = 0;
            int karantinaSayisi = 0;
            int sogukZincirSayisi = 0;

            for (Urun u : tumUrunler) {
                toplamAdet += u.getAdet();
                toplamDeger += (u.getFiyat() * u.getAdet());
                if (u.isKritikSeviyede()) {
                    kritikSayisi++;
                }
                IlacDetay detay = ilacDetaylari.get(u.getId());
                if (detay != null) {
                    if (detay.karantina)
                        karantinaSayisi++;
                    if (detay.sogukZincir)
                        sogukZincirSayisi++;
                    Long kalan = sktKalanGun(detay.skt);
                    if (kalan != null && kalan <= 90)
                        miadYaklasan++;
                }
            }

            String json = String.format(Locale.US,
                    "{\"urunCesidi\":%d,\"toplamStok\":%d,\"toplamDeger\":%.2f,\"kritikSayisi\":%d,\"depoSayisi\":%d,\"miadYaklasan\":%d,\"karantinaSayisi\":%d,\"sogukZincirSayisi\":%d}",
                    toplamCesit, toplamAdet, toplamDeger, kritikSayisi, depolar.size(), miadYaklasan, karantinaSayisi,
                    sogukZincirSayisi);

            cevapGonder(exchange, 200, "application/json; charset=UTF-8", json);
        }
    }

    /**
     * Ürün CRUD işlemlerini yönetir (GET, POST, DELETE).
     */
    private class UrunlerHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            String metod = exchange.getRequestMethod();

            if ("OPTIONS".equalsIgnoreCase(metod)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;

            if ("GET".equalsIgnoreCase(metod)) {
                verileriYukle();
                Map<String, String> qp = queryParcala(exchange.getRequestURI().getQuery());
                String sirala = qp.getOrDefault("sirala", "");
                List<Urun> urunler;

                if ("ad_artan".equalsIgnoreCase(sirala)) {
                    // BST in-order sıralaması (Ada göre A-Z)
                    urunler = urunBST.siraliListele();
                } else if ("fiyat_artan".equalsIgnoreCase(sirala) || "fiyat_azalan".equalsIgnoreCase(sirala)) {
                    // Merge Sort (arama.Siralama)
                    List<Urun> tum = urunTablosu.hepsiniAl();
                    Urun[] dizi = tum.toArray(new Urun[0]);
                    Siralama.sirala(dizi);
                    urunler = new ArrayList<>(Arrays.asList(dizi));
                    if ("fiyat_azalan".equalsIgnoreCase(sirala)) {
                        Collections.reverse(urunler);
                    }
                } else if ("fefo".equalsIgnoreCase(sirala)) {
                    // FEFO: Önce Miadı (SKT) En Yakın Olanlar
                    urunler = new ArrayList<>(urunTablosu.hepsiniAl());
                    urunler.sort((a, b) -> {
                        Long ga = sktKalanGun(ilacDetaylari.getOrDefault(a.getId(), new IlacDetay()).skt);
                        Long gb = sktKalanGun(ilacDetaylari.getOrDefault(b.getId(), new IlacDetay()).skt);
                        long va = ga == null ? Long.MAX_VALUE : ga;
                        long vb = gb == null ? Long.MAX_VALUE : gb;
                        return Long.compare(va, vb);
                    });
                } else {
                    urunler = urunTablosu.hepsiniAl();
                }

                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < urunler.size(); i++) {
                    sb.append(urunToJson(urunler.get(i)));
                    if (i < urunler.size() - 1)
                        sb.append(",");
                }
                sb.append("]");
                cevapGonder(exchange, 200, "application/json; charset=UTF-8", sb.toString());
            } else if ("POST".equalsIgnoreCase(metod)) {
                verileriYukle();
                // Ürün Ekle / Güncelle
                String body = istekGovdesiOku(exchange);
                Map<String, String> parametreler = jsonNesnesiParcala(body);

                try {
                    int id = Integer.parseInt(parametreler.get("id"));
                    String ad = csvTemizle(parametreler.getOrDefault("ad", ""));
                    String kategori = csvTemizle(parametreler.getOrDefault("kategori", ""));
                    double fiyat = Double.parseDouble(parametreler.getOrDefault("fiyat", "0").replace(',', '.'));
                    int adet = Integer.parseInt(parametreler.getOrDefault("adet", "0"));
                    int kritikSeviye = Integer.parseInt(parametreler.getOrDefault("kritikSeviye", "0"));
                    int depoId = Integer.parseInt(parametreler.getOrDefault("depoId", "1"));

                    if (id <= 0 || ad.isEmpty() || fiyat < 0 || adet < 0 || kritikSeviye < 0 || !depoVarMi(depoId)) {
                        throw new IllegalArgumentException("Ürün bilgileri geçersiz veya seçilen depo bulunamadı.");
                    }
                    String barkod = parametreler.containsKey("barkod") ? csvTemizle(parametreler.get("barkod")) : null;
                    if (barkod != null && !barkod.isEmpty() && !barkod.matches("\\d{8}")) {
                        throw new IllegalArgumentException("Barkod / GTIN tam olarak 8 rakamdan oluşmalıdır.");
                    }
                    Urun urun = urunTablosu.bul(id);
                    int eskiDepoStok = (urun == null) ? 0 : urun.getDepoAdedi(depoId);
                    int artis = adet - eskiDepoStok;
                    if (artis > 0) {
                        kapasiteKontrolEt(depoId, artis);
                    }
                    if (urun == null) {
                        urun = new Urun(id, ad, kategori, fiyat, adet, kritikSeviye, depoId);
                    } else {
                        urun.setAd(ad);
                        urun.setKategori(kategori);
                        urun.setFiyat(fiyat);
                        urun.setKritikSeviye(kritikSeviye);
                        urun.setDepoStok(depoId, adet);
                        if (adet > 0) {
                            urun.setDepoId(depoId);
                        }
                    }
                    urunTablosu.ekle(id, urun);

                    // Yardımcı ecza detaylarını kaydet (model/Urun.java değiştirilmeden)
                    IlacDetay detay = ilacDetaylari.getOrDefault(id, new IlacDetay());
                    if (barkod != null)
                        detay.barkod = barkod;
                    if (parametreler.containsKey("partiNo"))
                        detay.partiNo = csvTemizle(parametreler.get("partiNo"));
                    if (parametreler.containsKey("skt"))
                        detay.skt = csvTemizle(parametreler.get("skt"));
                    if (parametreler.containsKey("etkenMadde"))
                        detay.etkenMadde = csvTemizle(parametreler.get("etkenMadde"));
                    if (parametreler.containsKey("receteTuru")) {
                        String rt = csvTemizle(parametreler.get("receteTuru")).toUpperCase(Locale.ROOT);
                        detay.receteTuru = rt.isEmpty() ? "NORMAL" : rt;
                    }
                    if (parametreler.containsKey("rafKodu"))
                        detay.rafKodu = csvTemizle(parametreler.get("rafKodu"));
                    if (parametreler.containsKey("sogukZincir"))
                        detay.sogukZincir = Boolean.parseBoolean(parametreler.get("sogukZincir"));
                    if (parametreler.containsKey("karantina"))
                        detay.karantina = Boolean.parseBoolean(parametreler.get("karantina"));
                    ilacDetaylari.put(id, detay);

                    verileriKaydet();

                    cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                            "{\"basarili\":true,\"mesaj\":\"Ürün kaydedildi.\"}");
                } catch (Exception e) {
                    cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                            "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            } else if ("DELETE".equalsIgnoreCase(metod)) {
                verileriYukle();
                // Ürün Sil (?id=101)
                String query = exchange.getRequestURI().getQuery();
                Map<String, String> qp = queryParcala(query);
                if (qp.containsKey("id")) {
                    int id = Integer.parseInt(qp.get("id"));
                    Urun silinen = urunTablosu.sil(id);
                    if (silinen != null) {
                        ilacDetaylari.remove(id);
                        verileriKaydet();
                        cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                                "{\"basarili\":true,\"mesaj\":\"Ürün silindi.\"}");
                    } else {
                        cevapGonder(exchange, 404, "application/json; charset=UTF-8",
                                "{\"basarili\":false,\"hata\":\"Ürün bulunamadı.\"}");
                    }
                } else {
                    cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                            "{\"basarili\":false,\"hata\":\"ID belirtilmedi.\"}");
                }
            }
        }
    }

    /**
     * Depo listeleme ve ekleme işlemlerini yönetir.
     */
    private class DepolarHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            String metod = exchange.getRequestMethod();

            if ("OPTIONS".equalsIgnoreCase(metod)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;

            if ("GET".equalsIgnoreCase(metod)) {
                verileriYukle();
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < depolar.size(); i++) {
                    Depo d = depolar.get(i);
                    DepoDetay dd = depoDetaylari.getOrDefault(d.getId(), varsayilanDepoDetay(d));
                    boolean limitDisi = sicaklikLimitDisiMi(dd);
                    int mevcutStok = depoMevcutStok(d.getId());
                    boolean kapasiteAsildi = mevcutStok > d.getKapasite();
                    sb.append(String.format(Locale.US,
                            "{\"id\":%d,\"ad\":\"%s\",\"kapasite\":%d,\"konum\":\"%s\",\"sicaklik\":%.1f,\"tip\":\"%s\",\"sicaklikUyari\":%b,\"mevcutStok\":%d,\"kapasiteAsildi\":%b}",
                            d.getId(), escapeJson(d.getAd()), d.getKapasite(), escapeJson(d.getKonum()),
                            dd.sicaklik, escapeJson(dd.tip), limitDisi, mevcutStok, kapasiteAsildi));
                    if (i < depolar.size() - 1)
                        sb.append(",");
                }
                sb.append("]");
                cevapGonder(exchange, 200, "application/json; charset=UTF-8", sb.toString());
            } else if ("POST".equalsIgnoreCase(metod)) {
                verileriYukle();
                String body = istekGovdesiOku(exchange);
                Map<String, String> p = jsonNesnesiParcala(body);
                try {
                    int id = Integer.parseInt(p.get("id"));
                    String ad = csvTemizle(p.getOrDefault("ad", ""));
                    int kapasite = Integer.parseInt(p.getOrDefault("kapasite", "1000"));
                    String konum = csvTemizle(p.getOrDefault("konum", ""));

                    if (id <= 0 || ad.isEmpty() || kapasite <= 0 || konum.isEmpty()) {
                        throw new IllegalArgumentException("Depo bilgileri geçersiz.");
                    }

                    Depo mevcut = depolar.stream().filter(d -> d.getId() == id).findFirst().orElse(null);
                    if (mevcut != null) {
                        mevcut.setAd(ad);
                        mevcut.setKapasite(kapasite);
                        mevcut.setKonum(konum);
                    } else {
                        depolar.add(new Depo(id, ad, kapasite, konum));
                    }
                    if (p.containsKey("sicaklik") || p.containsKey("tip")) {
                        DepoDetay dd = depoDetaylari.getOrDefault(id, new DepoDetay());
                        if (p.containsKey("tip"))
                            dd.tip = csvTemizle(p.get("tip")).toUpperCase(Locale.ROOT);
                        if (p.containsKey("sicaklik"))
                            dd.sicaklik = Double.parseDouble(p.get("sicaklik").replace(',', '.'));
                        depoDetaylari.put(id, dd);
                    }
                    verileriKaydet();
                    cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                            "{\"basarili\":true,\"mesaj\":\"Depo kaydedildi.\"}");
                } catch (Exception e) {
                    cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                            "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            } else if ("DELETE".equalsIgnoreCase(metod)) {
                verileriYukle();
                Map<String, String> qp = queryParcala(exchange.getRequestURI().getQuery());
                if (!qp.containsKey("id")) {
                    cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                            "{\"basarili\":false,\"hata\":\"Depo ID belirtilmedi.\"}");
                    return;
                }
                try {
                    int id = Integer.parseInt(qp.get("id"));
                    if (!depoVarMi(id)) {
                        cevapGonder(exchange, 404, "application/json; charset=UTF-8",
                                "{\"basarili\":false,\"hata\":\"Depo bulunamadı.\"}");
                        return;
                    }
                    int mevcutStok = depoMevcutStok(id);
                    if (mevcutStok > 0) {
                        cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                                "{\"basarili\":false,\"hata\":\"Bu depoda hâlâ " + mevcutStok
                                        + " kutu stok var! Silmeden önce başka depoya transfer edin.\"}");
                        return;
                    }
                    depoYonetimi.depoSil(id);
                    depolar.removeIf(d -> d.getId() == id);
                    depoDetaylari.remove(id);
                    verileriKaydet();
                    cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                            "{\"basarili\":true,\"mesaj\":\"Depo silindi ve CSV güncellendi.\"}");
                } catch (Exception e) {
                    cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                            "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            }
        }
    }

    /**
     * Stok Giriş, Çıkış ve Transfer işlemlerini yönetir.
     */
    private class StokHareketiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;
            Kullanici islemYapanKullanici = aktifKullanici(exchange);

            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                verileriYukle();
                String body = istekGovdesiOku(exchange);
                Map<String, String> p = jsonNesnesiParcala(body);
                try {
                    int urunId = Integer.parseInt(p.get("urunId"));
                    String tur = p.get("tur"); // GIRIS, CIKIS, TRANSFER
                    int miktar = Integer.parseInt(p.get("miktar"));
                    String hedefEczane = csvTemizle(p.getOrDefault("hedefEczane", ""));

                    Urun urun = urunTablosu.bul(urunId);
                    if (urun == null) {
                        cevapGonder(exchange, 404, "application/json; charset=UTF-8",
                                "{\"basarili\":false,\"hata\":\"Ürün bulunamadı.\"}");
                        return;
                    }

                    // Karantina / Geri Çağırma ve Miadı Dolmuş İlaç Sevk Engeli
                    String blokaj = sevkBlokajHatasi(urunId, tur);
                    if (blokaj != null) {
                        cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                                "{\"basarili\":false,\"hata\":\"" + escapeJson(blokaj) + "\"}");
                        return;
                    }

                    int kaynakDepo = Integer.parseInt(p.getOrDefault("kaynakDepoId", String.valueOf(urun.getDepoId())));
                    if (miktar <= 0 || !depoVarMi(kaynakDepo)) {
                        throw new IllegalArgumentException("Miktar ve kaynak depo geçerli olmalıdır.");
                    }
                    int hedefDepo = kaynakDepo;

                    if (StokHareketi.TUR_GIRIS.equalsIgnoreCase(tur)) {
                        kapasiteKontrolEt(kaynakDepo, miktar);
                        urun.setDepoStok(kaynakDepo, urun.getDepoAdedi(kaynakDepo) + miktar);
                    } else if (StokHareketi.TUR_CIKIS.equalsIgnoreCase(tur)) {
                        int mevcutStok = urun.getDepoAdedi(kaynakDepo);
                        if (miktar > mevcutStok) {
                            cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                                    "{\"basarili\":false,\"hata\":\"Yetersiz stok! Seçilen depodaki stok: " + mevcutStok
                                            + "\"}");
                            return;
                        }
                        urun.setDepoStok(kaynakDepo, mevcutStok - miktar);
                    } else if (StokHareketi.TUR_TRANSFER.equalsIgnoreCase(tur)) {
                        hedefDepo = Integer.parseInt(p.get("hedefDepoId"));
                        if (kaynakDepo == hedefDepo || !depoVarMi(hedefDepo)) {
                            throw new IllegalArgumentException("Kaynak ve hedef depolar farklı ve geçerli olmalıdır.");
                        }
                        int kaynakStok = urun.getDepoAdedi(kaynakDepo);
                        if (miktar > kaynakStok) {
                            cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                                    "{\"basarili\":false,\"hata\":\"Yetersiz stok! Seçilen kaynak depoda " + kaynakStok
                                            + " adet var.\"}");
                            return;
                        }
                        kapasiteKontrolEt(hedefDepo, miktar);
                        urun.transferEt(kaynakDepo, hedefDepo, miktar);
                    } else {
                        throw new IllegalArgumentException("Geçersiz stok hareketi türü.");
                    }

                    urunTablosu.ekle(urunId, urun);
                    StokHareketi sh = new StokHareketi(urunId, tur.toUpperCase(), miktar, kaynakDepo, hedefDepo);
                    stokHareketleri.add(sh);
                    geriAlYigini.push(sh);
                    String yapanAd = islemYapanKullanici != null ? islemYapanKullanici.getAdSoyad() : "Sistem";
                    hareketDetaylari.put(sh.getTarih() + "|" + sh.getUrunId(), new String[] { yapanAd, hedefEczane });
                    verileriKaydet();
                    yiginVeKuyrukKaydet();

                    String yanit = String.format(Locale.US,
                            "{\"basarili\":true,\"yeniAdet\":%d,\"kaynakDepoAdedi\":%d,\"hedefDepoAdedi\":%d,\"stackBoyut\":%d}",
                            urun.getAdet(), urun.getDepoAdedi(kaynakDepo), urun.getDepoAdedi(hedefDepo),
                            geriAlYigini.boyut());
                    cevapGonder(exchange, 200, "application/json; charset=UTF-8", yanit);
                } catch (Exception e) {
                    cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                            "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            }
        }
    }

    /**
     * Geçmiş stok hareketlerini döner.
     */
    private class HareketlerHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;

            verileriYukle();

            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < stokHareketleri.size(); i++) {
                StokHareketi sh = stokHareketleri.get(i);
                String[] hDetay = hareketDetaylari.get(sh.getTarih() + "|" + sh.getUrunId());
                String islemYapan = hDetay != null ? hDetay[0] : "";
                String hedefEczane = hDetay != null ? hDetay[1] : "";
                sb.append(String.format(
                        "{\"urunId\":%d,\"tur\":\"%s\",\"miktar\":%d,\"tarih\":\"%s\",\"kaynakDepoId\":%d,\"hedefDepoId\":%d,\"islemYapan\":\"%s\",\"hedefEczane\":\"%s\"}",
                        sh.getUrunId(), escapeJson(sh.getTur()), sh.getMiktar(), escapeJson(sh.getTarih()),
                        sh.getKaynakDepoId(), sh.getHedefDepoId(),
                        escapeJson(islemYapan), escapeJson(hedefEczane)));
                if (i < stokHareketleri.size() - 1)
                    sb.append(",");
            }
            sb.append("]");
            cevapGonder(exchange, 200, "application/json; charset=UTF-8", sb.toString());
        }
    }

    // =========================================================================
    // VERİ YAPILARI ENTEGRASYON HANDLER'LARI
    // (Heap, BST, AVL, Stack Undo, Queue FIFO, Graf BFS)
    // =========================================================================

    /**
     * Min-Heap (islem.Heap) kullanarak en düşük stoklu ürünleri öncelik sırasıyla
     * döner.
     */
    private class KritikStokHeapHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;

            verileriYukle();
            List<Urun> sirali = kritikHeap.siraliKopyaAl();
            StringBuilder sb = new StringBuilder("[");
            int eklenen = 0;
            for (Urun u : sirali) {
                if (u.isKritikSeviyede()) {
                    if (eklenen++ > 0)
                        sb.append(",");
                    sb.append(urunToJson(u));
                }
            }
            sb.append("]");
            cevapGonder(exchange, 200, "application/json; charset=UTF-8", sb.toString());
        }
    }

    /**
     * BST (ada göre tam arama) ve AVL (fiyat aralığı sorgusu) arama uç noktası.
     * Örnekler:
     * GET /api/arama?tip=bst&q=XDsaprail
     * GET /api/arama?tip=avl&min=500&max=1000
     */
    private class AramaAgacHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;

            verileriYukle();
            Map<String, String> qp = queryParcala(exchange.getRequestURI().getQuery());
            String tip = qp.getOrDefault("tip", "avl");

            try {
                if ("bst".equalsIgnoreCase(tip)) {
                    String q = qp.getOrDefault("q", "").trim();
                    List<Urun> bulunanlar = q.isEmpty() ? Collections.emptyList() : urunBST.araHepsi(q);
                    StringBuilder sb = new StringBuilder("{\"yapi\":\"BST\",\"sonuclar\":[");
                    for (int i = 0; i < bulunanlar.size(); i++) {
                        if (i > 0)
                            sb.append(",");
                        sb.append(urunToJson(bulunanlar.get(i)));
                    }
                    sb.append("]}");
                    cevapGonder(exchange, 200, "application/json; charset=UTF-8", sb.toString());
                } else {
                    double min = Double.parseDouble(qp.getOrDefault("min", "0").replace(',', '.'));
                    double max = Double
                            .parseDouble(qp.getOrDefault("max", String.valueOf(Double.MAX_VALUE)).replace(',', '.'));
                    List<AVL.UrunBilgisi> aralik = urunAVL.fiyatAraligiAra(min, max);
                    List<Urun> eslesenler = new ArrayList<>();
                    Set<Integer> eklenenIdler = new HashSet<>();
                    for (AVL.UrunBilgisi bilgi : aralik) {
                        for (Urun u : urunBST.araHepsi(bilgi.getAd())) {
                            if (Double.compare(u.getFiyat(), bilgi.getFiyat()) == 0 && eklenenIdler.add(u.getId())) {
                                eslesenler.add(u);
                            }
                        }
                    }
                    StringBuilder sb = new StringBuilder("{\"yapi\":\"AVL\",\"sonuclar\":[");
                    for (int i = 0; i < eslesenler.size(); i++) {
                        if (i > 0)
                            sb.append(",");
                        sb.append(urunToJson(eslesenler.get(i)));
                    }
                    sb.append("]}");
                    cevapGonder(exchange, 200, "application/json; charset=UTF-8", sb.toString());
                }
            } catch (Exception e) {
                cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    /**
     * Stack (islem.Stack) geri alma yığınının durumunu döner.
     */
    private class StackDurumHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;

            StokHareketi son = geriAlYigini.peek();
            if (son == null) {
                cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                        "{\"boyut\":0,\"sonIslem\":null}");
                return;
            }
            String sonJson = String.format(
                    "{\"urunId\":%d,\"tur\":\"%s\",\"miktar\":%d,\"tarih\":\"%s\",\"kaynakDepoId\":%d,\"hedefDepoId\":%d}",
                    son.getUrunId(), escapeJson(son.getTur()), son.getMiktar(), escapeJson(son.getTarih()),
                    son.getKaynakDepoId(), son.getHedefDepoId());
            cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                    "{\"boyut\":" + geriAlYigini.boyut() + ",\"sonIslem\":" + sonJson + "}");
        }
    }

    /**
     * Stack (LIFO) ile son stok işlemini (GIRIS / CIKIS / TRANSFER) geri alır.
     */
    private class StokGeriAlHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                cevapGonder(exchange, 405, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"POST bekleniyor.\"}");
                return;
            }

            if (geriAlYigini.isEmpty()) {
                cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"Geri alınacak stok işlemi yok (Stack boş).\"}");
                return;
            }

            verileriYukle();
            StokHareketi son = geriAlYigini.peek();
            Urun urun = urunTablosu.bul(son.getUrunId());
            if (urun == null) {
                geriAlYigini.pop();
                yiginVeKuyrukKaydet();
                cevapGonder(exchange, 404, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"İlgili ürün artık mevcut değil; kayıt yığından temizlendi.\"}");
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
                    int mevcut = urun.getDepoAdedi(son.getKaynakDepoId());
                    urun.setDepoStok(son.getKaynakDepoId(), mevcut + son.getMiktar());
                } else if (StokHareketi.TUR_TRANSFER.equalsIgnoreCase(son.getTur())) {
                    urun.transferEt(son.getHedefDepoId(), son.getKaynakDepoId(), son.getMiktar());
                }

                geriAlYigini.pop();
                urunTablosu.ekle(urun.getId(), urun);
                // İlgili kaydı hareket geçmişinden ve detay tablosundan da temizle (sondan
                // arayarak)
                for (int i = stokHareketleri.size() - 1; i >= 0; i--) {
                    StokHareketi h = stokHareketleri.get(i);
                    if (h.getUrunId() == son.getUrunId()
                            && h.getTur().equals(son.getTur())
                            && h.getMiktar() == son.getMiktar()
                            && h.getTarih().equals(son.getTarih())) {
                        stokHareketleri.remove(i);
                        break;
                    }
                }
                hareketDetaylari.remove(son.getTarih() + "|" + son.getUrunId());
                verileriKaydet();
                yiginVeKuyrukKaydet();

                String yanit = String.format(
                        "{\"basarili\":true,\"mesaj\":\"Son %s işlemi (%d adet) Stack ile geri alındı.\",\"kalanStack\":%d}",
                        escapeJson(son.getTur()), son.getMiktar(), geriAlYigini.boyut());
                cevapGonder(exchange, 200, "application/json; charset=UTF-8", yanit);
            } catch (Exception e) {
                cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    /**
     * Queue (islem.Queue - FIFO) ile sipariş/talep kuyruğunu listeler ve kuyruğa
     * ekler.
     */
    private class SiparisKuyrukHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            String metod = exchange.getRequestMethod();
            if ("OPTIONS".equalsIgnoreCase(metod)) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;

            if ("GET".equalsIgnoreCase(metod)) {
                List<StokHareketi> bekleyen = siparisKuyrugu.hepsiniListele();
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < bekleyen.size(); i++) {
                    StokHareketi sh = bekleyen.get(i);
                    sb.append(String.format(
                            "{\"sira\":%d,\"urunId\":%d,\"tur\":\"%s\",\"miktar\":%d,\"tarih\":\"%s\",\"kaynakDepoId\":%d,\"hedefDepoId\":%d}",
                            i + 1, sh.getUrunId(), escapeJson(sh.getTur()), sh.getMiktar(), escapeJson(sh.getTarih()),
                            sh.getKaynakDepoId(), sh.getHedefDepoId()));
                    if (i < bekleyen.size() - 1)
                        sb.append(",");
                }
                sb.append("]");
                cevapGonder(exchange, 200, "application/json; charset=UTF-8", sb.toString());
            } else if ("POST".equalsIgnoreCase(metod)) {
                verileriYukle();
                Map<String, String> p = jsonNesnesiParcala(istekGovdesiOku(exchange));
                try {
                    int urunId = Integer.parseInt(p.get("urunId"));
                    String tur = p.getOrDefault("tur", StokHareketi.TUR_CIKIS).toUpperCase();
                    int miktar = Integer.parseInt(p.get("miktar"));
                    Urun urun = urunTablosu.bul(urunId);
                    if (urun == null) {
                        throw new IllegalArgumentException("Ürün bulunamadı.");
                    }
                    int kaynakDepo = Integer.parseInt(p.getOrDefault("kaynakDepoId", String.valueOf(urun.getDepoId())));
                    int hedefDepo = StokHareketi.TUR_TRANSFER.equals(tur)
                            ? Integer.parseInt(p.get("hedefDepoId"))
                            : kaynakDepo;
                    if (miktar <= 0 || !depoVarMi(kaynakDepo) || !depoVarMi(hedefDepo)) {
                        throw new IllegalArgumentException("Geçersiz miktar veya depo bilgisi.");
                    }
                    if (StokHareketi.TUR_TRANSFER.equals(tur) && kaynakDepo == hedefDepo) {
                        throw new IllegalArgumentException("Transfer için kaynak ve hedef depo farklı olmalıdır.");
                    }
                    String blokaj = sevkBlokajHatasi(urunId, tur);
                    if (blokaj != null) {
                        throw new IllegalArgumentException(blokaj);
                    }
                    StokHareketi talep = new StokHareketi(urunId, tur, miktar, kaynakDepo, hedefDepo);
                    String hedefEczane = csvTemizle(p.getOrDefault("hedefEczane", ""));
                    siparisKuyrugu.enqueue(talep);
                    if (!hedefEczane.isEmpty()) {
                        siparisHedefEczaneleri.put(talep, hedefEczane);
                    }
                    yiginVeKuyrukKaydet();
                    cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                            "{\"basarili\":true,\"kuyrukBoyutu\":" + siparisKuyrugu.boyut()
                                    + ",\"mesaj\":\"Talep FIFO kuyruğuna eklendi.\"}");
                } catch (Exception e) {
                    cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                            "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
                }
            }
        }
    }

    /**
     * Queue (FIFO) başındaki en eski siparişi dequeue edip uygular ve Stack'e
     * kaydeder.
     */
    private class SiparisIsleHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                cevapGonder(exchange, 405, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"POST bekleniyor.\"}");
                return;
            }

            if (siparisKuyrugu.isEmpty()) {
                cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"Kuyrukta bekleyen sipariş yok (Queue boş).\"}");
                return;
            }

            verileriYukle();
            Kullanici islemYapanKullanici = aktifKullanici(exchange);
            StokHareketi talep = siparisKuyrugu.peek();
            Urun urun = urunTablosu.bul(talep.getUrunId());
            if (urun == null) {
                siparisKuyrugu.dequeue();
                siparisHedefEczaneleri.remove(talep);
                yiginVeKuyrukKaydet();
                cevapGonder(exchange, 404, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"Siparişteki ürün bulunamadığı için kuyruktan çıkarıldı.\"}");
                return;
            }

            try {
                // Karantina / Geri Çağırma ve Miadı Dolmuş İlaç Sevk Engeli
                String blokaj = sevkBlokajHatasi(talep.getUrunId(), talep.getTur());
                if (blokaj != null) {
                    throw new IllegalArgumentException(blokaj);
                }

                if (StokHareketi.TUR_GIRIS.equalsIgnoreCase(talep.getTur())) {
                    kapasiteKontrolEt(talep.getKaynakDepoId(), talep.getMiktar());
                    urun.setDepoStok(talep.getKaynakDepoId(),
                            urun.getDepoAdedi(talep.getKaynakDepoId()) + talep.getMiktar());
                } else if (StokHareketi.TUR_CIKIS.equalsIgnoreCase(talep.getTur())) {
                    int mevcut = urun.getDepoAdedi(talep.getKaynakDepoId());
                    if (talep.getMiktar() > mevcut) {
                        throw new IllegalArgumentException(
                                "Yetersiz stok! Mevcut: " + mevcut + ", Talep: " + talep.getMiktar());
                    }
                    urun.setDepoStok(talep.getKaynakDepoId(), mevcut - talep.getMiktar());
                } else if (StokHareketi.TUR_TRANSFER.equalsIgnoreCase(talep.getTur())) {
                    kapasiteKontrolEt(talep.getHedefDepoId(), talep.getMiktar());
                    urun.transferEt(talep.getKaynakDepoId(), talep.getHedefDepoId(), talep.getMiktar());
                }

                siparisKuyrugu.dequeue();
                String hedefEczane = siparisHedefEczaneleri.remove(talep);
                if (hedefEczane == null)
                    hedefEczane = "";
                urunTablosu.ekle(urun.getId(), urun);
                StokHareketi islenen = new StokHareketi(talep.getUrunId(), talep.getTur(), talep.getMiktar(),
                        talep.getKaynakDepoId(), talep.getHedefDepoId());
                stokHareketleri.add(islenen);
                geriAlYigini.push(islenen);
                String yapanAd = islemYapanKullanici != null ? islemYapanKullanici.getAdSoyad() : "Sistem";
                hareketDetaylari.put(islenen.getTarih() + "|" + islenen.getUrunId(),
                        new String[] { yapanAd, hedefEczane });
                verileriKaydet();
                yiginVeKuyrukKaydet();

                cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                        "{\"basarili\":true,\"mesaj\":\"Sıradaki sipariş (" + escapeJson(talep.getTur()) + " - "
                                + talep.getMiktar() + " adet) Queue'dan işlendi.\",\"kalanKuyruk\":"
                                + siparisKuyrugu.boyut() + "}");
            } catch (Exception e) {
                cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    /**
     * Graf (depo.Graf - BFS) kullanarak iki depo arasındaki en az aktarmalı rotayı
     * hesaplar.
     */
    private class DepoRotaGrafHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;

            verileriYukle();
            Map<String, String> qp = queryParcala(exchange.getRequestURI().getQuery());
            try {
                int kaynakId = Integer.parseInt(qp.get("kaynak"));
                int hedefId = Integer.parseInt(qp.get("hedef"));
                int kaynakIdx = depoIndexBul(kaynakId);
                int hedefIdx = depoIndexBul(hedefId);
                if (kaynakIdx == -1 || hedefIdx == -1) {
                    throw new IllegalArgumentException("Depo bulunamadı.");
                }
                int adim = depoGrafi.enKisaYolBFS(kaynakIdx, hedefIdx);
                List<Integer> rotaIndeksleri = depoGrafi.enKisaRotaBFS(kaynakIdx, hedefIdx);

                StringBuilder rotaJson = new StringBuilder("[");
                for (int i = 0; i < rotaIndeksleri.size(); i++) {
                    Depo d = depolar.get(rotaIndeksleri.get(i));
                    if (i > 0)
                        rotaJson.append(",");
                    rotaJson.append(String.format("{\"id\":%d,\"ad\":\"%s\",\"konum\":\"%s\"}",
                            d.getId(), escapeJson(d.getAd()), escapeJson(d.getKonum())));
                }
                rotaJson.append("]");

                cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                        "{\"yapi\":\"Graf (BFS)\",\"adimSayisi\":" + adim + ",\"rota\":" + rotaJson + "}");
            } catch (Exception e) {
                cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    private int depoIndexBul(int depoId) {
        for (int i = 0; i < depolar.size(); i++) {
            if (depolar.get(i).getId() == depoId) {
                return i;
            }
        }
        return -1;
    }

    // =========================================================================
    // KİMLİK DOĞRULAMA (AUTH) HANDLER SINIFLARI
    // =========================================================================

    private class AuthKayitHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                cevapGonder(exchange, 405, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"Yalnızca POST desteklenir.\"}");
                return;
            }

            kullanicilariYukle();
            Map<String, String> p = jsonNesnesiParcala(istekGovdesiOku(exchange));
            String tc = p.getOrDefault("tcKimlik", "").trim();
            String adSoyad = csvTemizle(p.getOrDefault("adSoyad", ""));
            String sifre = p.getOrDefault("sifre", "");

            if (!Kullanici.tcGecerliMi(tc)) {
                cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"TC Kimlik No 11 haneli rakam olmalı, 0 ile başlamamalı ve tek sayı ile bitmemelidir.\"}");
                return;
            }
            if (adSoyad.length() < 2) {
                cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"Kullanıcı adı (Ad Soyad) en az 2 karakter olmalıdır.\"}");
                return;
            }
            if (sifre.length() < 4) {
                cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"Şifre en az 4 karakter olmalıdır.\"}");
                return;
            }
            if (kullanicilar.containsKey(tc)) {
                cevapGonder(exchange, 409, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"Bu TC Kimlik No ile zaten bir hesap kayıtlı.\"}");
                return;
            }

            Kullanici yeni = Kullanici.yeniOlustur(tc, adSoyad, sifre);
            kullanicilar.put(tc, yeni);
            kullanicilariKaydet();

            String token = oturumOlustur(yeni);
            cookieAyarla(exchange, token);
            String yanit = String.format(
                    "{\"basarili\":true,\"mesaj\":\"Üyelik oluşturuldu.\",\"kullanici\":{\"tcKimlik\":\"%s\",\"adSoyad\":\"%s\"}}",
                    escapeJson(yeni.getTcKimlik()), escapeJson(yeni.getAdSoyad()));
            cevapGonder(exchange, 200, "application/json; charset=UTF-8", yanit);
        }
    }

    private class AuthGirisHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                cevapGonder(exchange, 405, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"Yalnızca POST desteklenir.\"}");
                return;
            }

            kullanicilariYukle();
            Map<String, String> p = jsonNesnesiParcala(istekGovdesiOku(exchange));
            String tc = p.getOrDefault("tcKimlik", "").trim();
            String sifre = p.getOrDefault("sifre", "");

            if (!Kullanici.tcGecerliMi(tc) || sifre.isEmpty()) {
                cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"TC Kimlik No 11 haneli rakam olmalı, 0 ile başlamamalı ve tek sayı ile bitmemelidir.\"}");
                return;
            }

            Kullanici kullanici = kullanicilar.get(tc);
            if (kullanici == null || !kullanici.sifreDogrula(sifre)) {
                cevapGonder(exchange, 401, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"TC Kimlik No veya şifre hatalı.\"}");
                return;
            }

            String token = oturumOlustur(kullanici);
            cookieAyarla(exchange, token);
            String yanit = String.format(
                    "{\"basarili\":true,\"mesaj\":\"Giriş başarılı.\",\"kullanici\":{\"tcKimlik\":\"%s\",\"adSoyad\":\"%s\"}}",
                    escapeJson(kullanici.getTcKimlik()), escapeJson(kullanici.getAdSoyad()));
            cevapGonder(exchange, 200, "application/json; charset=UTF-8", yanit);
        }
    }

    private class AuthCikisHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            String token = tokenAl(exchange);
            if (token != null) {
                oturumlar.remove(token);
            }
            cookieTemizle(exchange);
            cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                    "{\"basarili\":true,\"mesaj\":\"Çıkış yapıldı.\"}");
        }
    }

    private class AuthMeHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            Kullanici k = aktifKullanici(exchange);
            if (k == null) {
                cevapGonder(exchange, 200, "application/json; charset=UTF-8", "{\"oturumAcik\":false}");
                return;
            }
            String yanit = String.format(
                    "{\"oturumAcik\":true,\"tcKimlik\":\"%s\",\"adSoyad\":\"%s\"}",
                    escapeJson(k.getTcKimlik()), escapeJson(k.getAdSoyad()));
            cevapGonder(exchange, 200, "application/json; charset=UTF-8", yanit);
        }
    }

    private String oturumOlustur(Kullanici kullanici) {
        byte[] bytes = new byte[32];
        TOKEN_URETICI.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        oturumlar.put(token, kullanici);
        return token;
    }

    private String tokenAl(HttpExchange exchange) {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        List<String> cookies = exchange.getRequestHeaders().get("Cookie");
        if (cookies != null) {
            for (String header : cookies) {
                for (String parca : header.split(";")) {
                    String[] kv = parca.trim().split("=", 2);
                    if (kv.length == 2 && COOKIE_ADI.equals(kv[0].trim())) {
                        return kv[1].trim();
                    }
                }
            }
        }
        return null;
    }

    private Kullanici aktifKullanici(HttpExchange exchange) {
        String token = tokenAl(exchange);
        return token == null ? null : oturumlar.get(token);
    }

    private Kullanici oturumKontrol(HttpExchange exchange) throws IOException {
        Kullanici k = aktifKullanici(exchange);
        if (k == null) {
            cevapGonder(exchange, 401, "application/json; charset=UTF-8",
                    "{\"basarili\":false,\"hata\":\"Bu işlem için giriş yapmanız gerekiyor.\"}");
            return null;
        }
        return k;
    }

    private void cookieAyarla(HttpExchange exchange, String token) {
        exchange.getResponseHeaders().add("Set-Cookie",
                COOKIE_ADI + "=" + token + "; Path=/; HttpOnly; SameSite=Lax");
    }

    private void cookieTemizle(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Set-Cookie",
                COOKIE_ADI + "=; Path=/; HttpOnly; Max-Age=0; SameSite=Lax");
    }

    /**
     * Karantina / Parti Geri Çağırma (Recall) yönetimi.
     * POST /api/karantina {"urunId": 1, "karantina": true} veya {"partiNo":
     * "LOT-2026A", "karantina": true}
     */
    private class KarantinaHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                cevapGonder(exchange, 405, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"POST bekleniyor.\"}");
                return;
            }

            verileriYukle();
            Map<String, String> p = jsonNesnesiParcala(istekGovdesiOku(exchange));
            boolean durum = Boolean.parseBoolean(p.getOrDefault("karantina", "true"));
            String partiNo = p.getOrDefault("partiNo", "").trim();
            int etkilenen = 0;

            if (!partiNo.isEmpty()) {
                for (Urun u : urunTablosu.hepsiniAl()) {
                    IlacDetay d = ilacDetaylari.get(u.getId());
                    if (d != null && d.partiNo.equalsIgnoreCase(partiNo)) {
                        d.karantina = durum;
                        etkilenen++;
                    }
                }
            } else if (p.containsKey("urunId")) {
                int uid = Integer.parseInt(p.get("urunId"));
                if (urunTablosu.bul(uid) != null) {
                    IlacDetay d = ilacDetaylari.getOrDefault(uid, new IlacDetay());
                    d.karantina = durum;
                    ilacDetaylari.put(uid, d);
                    etkilenen = 1;
                }
            }

            if (etkilenen == 0) {
                cevapGonder(exchange, 404, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"Eşleşen ilaç veya parti bulunamadı.\"}");
                return;
            }
            eczaDetaylariKaydet();
            cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                    "{\"basarili\":true,\"etkilenen\":" + etkilenen + ",\"mesaj\":\"" +
                            (durum ? etkilenen + " ilaç karantinaya/geri çağırmaya alındı."
                                    : etkilenen + " ilaç karantinadan çıkarıldı.")
                            + "\"}");
        }
    }

    /**
     * Depo sıcaklık ve tip (Soğuk Zincir / Oda Sıcaklığı) güncelleme uç noktası.
     */
    private class DepoDetayHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            corsEkle(exchange);
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (oturumKontrol(exchange) == null)
                return;
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                cevapGonder(exchange, 405, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"POST bekleniyor.\"}");
                return;
            }

            verileriYukle();
            Map<String, String> p = jsonNesnesiParcala(istekGovdesiOku(exchange));
            try {
                int depoId = Integer.parseInt(p.get("depoId"));
                if (!depoVarMi(depoId)) {
                    throw new IllegalArgumentException("Depo bulunamadı.");
                }
                DepoDetay dd = depoDetaylari.getOrDefault(depoId, new DepoDetay());
                if (p.containsKey("tip"))
                    dd.tip = csvTemizle(p.get("tip")).toUpperCase(Locale.ROOT);
                if (p.containsKey("sicaklik"))
                    dd.sicaklik = Double.parseDouble(p.get("sicaklik").replace(',', '.'));
                depoDetaylari.put(depoId, dd);
                eczaDetaylariKaydet();
                cevapGonder(exchange, 200, "application/json; charset=UTF-8",
                        "{\"basarili\":true,\"mesaj\":\"Depo sıcaklık / soğuk zincir ayarı güncellendi.\"}");
            } catch (Exception e) {
                cevapGonder(exchange, 400, "application/json; charset=UTF-8",
                        "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
            }
        }
    }

    private DepoDetay varsayilanDepoDetay(Depo d) {
        DepoDetay dd = new DepoDetay();
        String ad = d.getAd() == null ? "" : d.getAd().toLowerCase(Locale.ROOT);
        if (ad.contains("soğuk") || ad.contains("soguk") || d.getId() == 1) {
            dd.tip = "SOGUK";
            dd.sicaklik = 4.2;
        } else {
            dd.tip = "ODA";
            dd.sicaklik = 20.4;
        }
        return dd;
    }

    private boolean sicaklikLimitDisiMi(DepoDetay dd) {
        if ("SOGUK".equalsIgnoreCase(dd.tip)) {
            return dd.sicaklik < 2.0 || dd.sicaklik > 8.0;
        }
        return dd.sicaklik < 15.0 || dd.sicaklik > 25.0;
    }

    private Long sktKalanGun(String skt) {
        if (skt == null || skt.trim().isEmpty())
            return null;
        try {
            LocalDate tarih = LocalDate.parse(skt.trim());
            return ChronoUnit.DAYS.between(LocalDate.now(), tarih);
        } catch (Exception e) {
            return null;
        }
    }

    // =========================================================================
    // YARDIMCI METOTLAR
    // =========================================================================

    private String urunToJson(Urun u) {
        StringBuilder stokDagilimi = new StringBuilder("[");
        int index = 0;
        for (Map.Entry<Integer, Integer> stok : u.getDepoStoklari().entrySet()) {
            if (index++ > 0) {
                stokDagilimi.append(",");
            }
            stokDagilimi.append(String.format("{\"depoId\":%d,\"adet\":%d}", stok.getKey(), stok.getValue()));
        }
        stokDagilimi.append("]");
        IlacDetay d = ilacDetaylari.getOrDefault(u.getId(), new IlacDetay());
        Long kalanGun = sktKalanGun(d.skt);
        String kalanGunJson = kalanGun == null ? "null" : String.valueOf(kalanGun);
        return String.format(Locale.US,
                "{\"id\":%d,\"ad\":\"%s\",\"kategori\":\"%s\",\"fiyat\":%.2f,\"adet\":%d,\"kritikSeviye\":%d,\"depoId\":%d,\"depoStoklari\":%s,\"kritik\":%b,"
                        +
                        "\"barkod\":\"%s\",\"partiNo\":\"%s\",\"skt\":\"%s\",\"sktKalanGun\":%s,\"etkenMadde\":\"%s\",\"receteTuru\":\"%s\",\"rafKodu\":\"%s\",\"sogukZincir\":%b,\"karantina\":%b}",
                u.getId(), escapeJson(u.getAd()), escapeJson(u.getKategori()), u.getFiyat(), u.getAdet(),
                u.getKritikSeviye(), u.getDepoId(), stokDagilimi, u.isKritikSeviyede(),
                escapeJson(d.barkod), escapeJson(d.partiNo), escapeJson(d.skt), kalanGunJson, escapeJson(d.etkenMadde),
                escapeJson(d.receteTuru), escapeJson(d.rafKodu), d.sogukZincir, d.karantina);
    }

    private boolean depoVarMi(int depoId) {
        return depoBul(depoId) != null;
    }

    private Depo depoBul(int depoId) {
        for (Depo d : depolar) {
            if (d.getId() == depoId) {
                return d;
            }
        }
        return null;
    }

    private int depoMevcutStok(int depoId) {
        int toplam = 0;
        for (Urun u : urunTablosu.hepsiniAl()) {
            toplam += u.getDepoAdedi(depoId);
        }
        return toplam;
    }

    private void kapasiteKontrolEt(int depoId, int eklenecekMiktar) {
        if (eklenecekMiktar <= 0)
            return;
        Depo depo = depoBul(depoId);
        if (depo == null) {
            throw new IllegalArgumentException("Seçilen depo bulunamadı.");
        }
        int mevcut = depoMevcutStok(depoId);
        if ((long) mevcut + eklenecekMiktar > depo.getKapasite()) {
            int bosAlan = Math.max(0, depo.getKapasite() - mevcut);
            throw new IllegalArgumentException(
                    "Kapasite aşıldı! " + depo.getAd() + " kapasitesi: " + depo.getKapasite()
                            + ", mevcut stok: " + mevcut + ", kalan boş alan: " + bosAlan + " kutu.");
        }
    }

    private String sevkBlokajHatasi(int urunId, String tur) {
        IlacDetay detay = ilacDetaylari.get(urunId);
        if (detay == null)
            return null;
        if (StokHareketi.TUR_CIKIS.equalsIgnoreCase(tur) || StokHareketi.TUR_TRANSFER.equalsIgnoreCase(tur)) {
            if (detay.karantina) {
                return "BLOKAJ: Bu ilaç karantina / geri çağırma (Recall) altında olduğu için sevk veya transfer edilemez!";
            }
            if (StokHareketi.TUR_CIKIS.equalsIgnoreCase(tur)) {
                Long kalan = sktKalanGun(detay.skt);
                if (kalan != null && kalan < 0) {
                    return "BLOKAJ: Miadı (SKT) dolmuş ilaç eczaneye sevk edilemez!";
                }
            }
        }
        return null;
    }

    private String csvTemizle(String metin) {
        if (metin == null)
            return "";
        return metin.replace(',', ' ').replace('\r', ' ').replace('\n', ' ').trim();
    }

    private void cevapGonder(HttpExchange exchange, int kod, String contentType, String yanit) throws IOException {
        byte[] bytes = yanit.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store, no-cache, must-revalidate");
        exchange.getResponseHeaders().set("Pragma", "no-cache");
        corsEkle(exchange);
        exchange.sendResponseHeaders(kod, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void corsEkle(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private String istekGovdesiOku(HttpExchange exchange) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String satir;
            while ((satir = reader.readLine()) != null) {
                sb.append(satir);
            }
            return sb.toString();
        }
    }

    /**
     * Harici kütüphane olmadan kaçış karakterlerini (tırnak, ters eğik çizgi, satır
     * sonu, unicode) ve
     * metin içi virgül/iki noktayı güvenli biçimde ayrıştıran tek seviyeli JSON
     * nesne okuyucu.
     */
    private Map<String, String> jsonNesnesiParcala(String json) {
        Map<String, String> sonuc = new HashMap<>();
        if (json == null || json.trim().isEmpty())
            return sonuc;

        String s = json.trim();
        int len = s.length();
        int i = 0;
        if (i < len && s.charAt(i) == '{')
            i++;

        while (i < len) {
            while (i < len && (Character.isWhitespace(s.charAt(i)) || s.charAt(i) == ','))
                i++;
            if (i >= len || s.charAt(i) == '}')
                break;

            String anahtar;
            if (s.charAt(i) == '"') {
                int[] nextIdx = new int[1];
                anahtar = jsonStringOku(s, i, nextIdx);
                i = nextIdx[0];
            } else {
                int bas = i;
                while (i < len && s.charAt(i) != ':' && s.charAt(i) != '}')
                    i++;
                anahtar = s.substring(bas, i).trim();
            }

            while (i < len && Character.isWhitespace(s.charAt(i)))
                i++;
            if (i >= len || s.charAt(i) != ':')
                break;
            i++; // ':' atla
            while (i < len && Character.isWhitespace(s.charAt(i)))
                i++;
            if (i >= len)
                break;

            String deger;
            char c = s.charAt(i);
            if (c == '"') {
                int[] nextIdx = new int[1];
                deger = jsonStringOku(s, i, nextIdx);
                i = nextIdx[0];
            } else {
                int bas = i;
                while (i < len && s.charAt(i) != ',' && s.charAt(i) != '}')
                    i++;
                deger = s.substring(bas, i).trim();
                if ("null".equals(deger))
                    deger = "";
            }
            sonuc.put(anahtar, deger);
        }
        return sonuc;
    }

    private String jsonStringOku(String s, int baslangic, int[] sonrakiIndex) {
        StringBuilder sb = new StringBuilder();
        int i = baslangic + 1; // açılış tırnağını atla
        int len = s.length();
        while (i < len) {
            char c = s.charAt(i++);
            if (c == '"') {
                break;
            }
            if (c == '\\' && i < len) {
                char esc = s.charAt(i++);
                switch (esc) {
                    case '"':
                        sb.append('"');
                        break;
                    case '\\':
                        sb.append('\\');
                        break;
                    case '/':
                        sb.append('/');
                        break;
                    case 'b':
                        sb.append('\b');
                        break;
                    case 'f':
                        sb.append('\f');
                        break;
                    case 'n':
                        sb.append('\n');
                        break;
                    case 'r':
                        sb.append('\r');
                        break;
                    case 't':
                        sb.append('\t');
                        break;
                    case 'u':
                        if (i + 4 <= len) {
                            try {
                                sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                                i += 4;
                            } catch (NumberFormatException ignored) {
                                sb.append("\\u");
                            }
                        }
                        break;
                    default:
                        sb.append(esc);
                        break;
                }
            } else {
                sb.append(c);
            }
        }
        sonrakiIndex[0] = i;
        return sb.toString();
    }

    private Map<String, String> queryParcala(String query) {
        Map<String, String> sonuc = new HashMap<>();
        if (query == null)
            return sonuc;
        for (String param : query.split("&")) {
            String[] entry = param.split("=");
            if (entry.length > 1) {
                sonuc.put(entry[0], URLDecoder.decode(entry[1], StandardCharsets.UTF_8));
            }
        }
        return sonuc;
    }

    private String escapeJson(String s) {
        if (s == null)
            return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
