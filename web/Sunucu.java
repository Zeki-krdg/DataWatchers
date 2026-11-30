package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import model.Depo;
import model.StokHareketi;
import model.Urun;
import veri.DosyaYoneticisi;
import veri.HashTable;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * DataWatchers Web Sunucusu.
 * Saf Java (com.sun.net.httpserver) kullanarak harici kütüphane gerektirmeden
 * REST API ve modern Web Arayüzü sunar.
 */
public class Sunucu {

    private static final int PORT = Integer.getInteger("datawatchers.port", 8080);
    private static final String DOSYA_URUNLER = "data/urunler.csv";
    private static final String DOSYA_DEPOLAR = "data/depolar.csv";
    private static final String DOSYA_HAREKETLER = "data/stok_hareketleri.csv";
    private static final String DOSYA_HTML = "web/index.html";

    private final HashTable urunTablosu;
    private final List<Depo> depolar;
    private final List<StokHareketi> stokHareketleri;

    public Sunucu() {
        this.urunTablosu = new HashTable();
        this.depolar = new ArrayList<>();
        this.stokHareketleri = new ArrayList<>();
        verileriYukle();
    }

    private synchronized void verileriYukle() {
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

    private synchronized void verileriKaydet() {
        DosyaYoneticisi.urunleriKaydet(urunTablosu.hepsiniAl(), DOSYA_URUNLER);
        DosyaYoneticisi.depolariKaydet(depolar, DOSYA_DEPOLAR);
        DosyaYoneticisi.hareketleriKaydet(stokHareketleri, DOSYA_HAREKETLER);
    }

    public void baslat() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // Web Sayfası
        server.createContext("/", new StatikSayfaHandler());

        // REST API Uç Noktaları
        server.createContext("/api/durum", new DurumHandler());
        server.createContext("/api/urunler", new UrunlerHandler());
        server.createContext("/api/depolar", new DepolarHandler());
        server.createContext("/api/stok-hareketi", new StokHareketiHandler());
        server.createContext("/api/hareketler", new HareketlerHandler());

        server.setExecutor(java.util.concurrent.Executors.newSingleThreadExecutor());
        server.start();

        System.out.println("=========================================================");
        System.out.println("🌐 DataWatchers Web Sunucusu Başlatıldı!");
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

            verileriYukle();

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

            String json = String.format(Locale.US,
                    "{\"urunCesidi\":%d,\"toplamStok\":%d,\"toplamDeger\":%.2f,\"kritikSayisi\":%d,\"depoSayisi\":%d}",
                    toplamCesit, toplamAdet, toplamDeger, kritikSayisi, depolar.size());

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

            if ("GET".equalsIgnoreCase(metod)) {
                verileriYukle();
                // Tüm ürünleri JSON olarak listele
                List<Urun> urunler = urunTablosu.hepsiniAl();
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < urunler.size(); i++) {
                    sb.append(urunToJson(urunler.get(i)));
                    if (i < urunler.size() - 1) sb.append(",");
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
                    String ad = parametreler.getOrDefault("ad", "").trim();
                    String kategori = parametreler.getOrDefault("kategori", "").trim();
                    double fiyat = Double.parseDouble(parametreler.getOrDefault("fiyat", "0").replace(',', '.'));
                    int adet = Integer.parseInt(parametreler.getOrDefault("adet", "0"));
                    int kritikSeviye = Integer.parseInt(parametreler.getOrDefault("kritikSeviye", "0"));
                    int depoId = Integer.parseInt(parametreler.getOrDefault("depoId", "1"));

                    if (id <= 0 || ad.isEmpty() || fiyat < 0 || adet < 0 || kritikSeviye < 0 || !depoVarMi(depoId)) {
                        throw new IllegalArgumentException("Ürün bilgileri geçersiz veya seçilen depo bulunamadı.");
                    }
                    Urun urun = urunTablosu.bul(id);
                    if (urun == null) {
                        urun = new Urun(id, ad, kategori, fiyat, adet, kritikSeviye, depoId);
                    } else {
                        urun.setAd(ad);
                        urun.setKategori(kategori);
                        urun.setFiyat(fiyat);
                        urun.setKritikSeviye(kritikSeviye);
                        urun.setDepoId(depoId);
                        urun.setDepoStok(depoId, adet);
                    }
                    urunTablosu.ekle(id, urun);
                    verileriKaydet();

                    cevapGonder(exchange, 200, "application/json; charset=UTF-8", "{\"basarili\":true,\"mesaj\":\"Ürün kaydedildi.\"}");
                } catch (Exception e) {
                    cevapGonder(exchange, 400, "application/json; charset=UTF-8", "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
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
                        verileriKaydet();
                        cevapGonder(exchange, 200, "application/json; charset=UTF-8", "{\"basarili\":true,\"mesaj\":\"Ürün silindi.\"}");
                    } else {
                        cevapGonder(exchange, 404, "application/json; charset=UTF-8", "{\"basarili\":false,\"hata\":\"Ürün bulunamadı.\"}");
                    }
                } else {
                    cevapGonder(exchange, 400, "application/json; charset=UTF-8", "{\"basarili\":false,\"hata\":\"ID belirtilmedi.\"}");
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

            if ("GET".equalsIgnoreCase(metod)) {
                verileriYukle();
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < depolar.size(); i++) {
                    Depo d = depolar.get(i);
                    sb.append(String.format("{\"id\":%d,\"ad\":\"%s\",\"kapasite\":%d,\"konum\":\"%s\"}",
                            d.getId(), escapeJson(d.getAd()), d.getKapasite(), escapeJson(d.getKonum())));
                    if (i < depolar.size() - 1) sb.append(",");
                }
                sb.append("]");
                cevapGonder(exchange, 200, "application/json; charset=UTF-8", sb.toString());
            } else if ("POST".equalsIgnoreCase(metod)) {
                String body = istekGovdesiOku(exchange);
                Map<String, String> p = jsonNesnesiParcala(body);
                try {
                    int id = Integer.parseInt(p.get("id"));
                    String ad = p.getOrDefault("ad", "").trim();
                    int kapasite = Integer.parseInt(p.getOrDefault("kapasite", "1000"));
                    String konum = p.getOrDefault("konum", "").trim();

                    depolar.add(new Depo(id, ad, kapasite, konum));
                    verileriKaydet();
                    cevapGonder(exchange, 200, "application/json; charset=UTF-8", "{\"basarili\":true,\"mesaj\":\"Depo eklendi.\"}");
                } catch (Exception e) {
                    cevapGonder(exchange, 400, "application/json; charset=UTF-8", "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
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

            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                verileriYukle();
                String body = istekGovdesiOku(exchange);
                Map<String, String> p = jsonNesnesiParcala(body);
                try {
                    int urunId = Integer.parseInt(p.get("urunId"));
                    String tur = p.get("tur"); // GIRIS, CIKIS, TRANSFER
                    int miktar = Integer.parseInt(p.get("miktar"));

                    Urun urun = urunTablosu.bul(urunId);
                    if (urun == null) {
                        cevapGonder(exchange, 404, "application/json; charset=UTF-8", "{\"basarili\":false,\"hata\":\"Ürün bulunamadı.\"}");
                        return;
                    }

                    int kaynakDepo = Integer.parseInt(p.getOrDefault("kaynakDepoId", String.valueOf(urun.getDepoId())));
                    if (miktar <= 0 || !depoVarMi(kaynakDepo)) {
                        throw new IllegalArgumentException("Miktar ve kaynak depo geçerli olmalıdır.");
                    }
                    int hedefDepo = kaynakDepo;

                    if (StokHareketi.TUR_GIRIS.equalsIgnoreCase(tur)) {
                        urun.setDepoStok(kaynakDepo, urun.getDepoAdedi(kaynakDepo) + miktar);
                    } else if (StokHareketi.TUR_CIKIS.equalsIgnoreCase(tur)) {
                        int mevcutStok = urun.getDepoAdedi(kaynakDepo);
                        if (miktar > mevcutStok) {
                            cevapGonder(exchange, 400, "application/json; charset=UTF-8", "{\"basarili\":false,\"hata\":\"Yetersiz stok! Seçilen depodaki stok: " + mevcutStok + "\"}");
                            return;
                        }
                        urun.setDepoStok(kaynakDepo, mevcutStok - miktar);
                    } else if (StokHareketi.TUR_TRANSFER.equalsIgnoreCase(tur)) {
                        hedefDepo = Integer.parseInt(p.get("hedefDepoId"));
                        int kaynakStok = urun.getDepoAdedi(kaynakDepo);
                        if (kaynakDepo == hedefDepo || !depoVarMi(hedefDepo)) {
                            throw new IllegalArgumentException("Kaynak ve hedef depolar farklı ve geçerli olmalıdır.");
                        }
                        if (miktar > kaynakStok) {
                            cevapGonder(exchange, 400, "application/json; charset=UTF-8", "{\"basarili\":false,\"hata\":\"Yetersiz stok! Seçilen kaynak depoda " + kaynakStok + " adet var.\"}");
                            return;
                        }
                        urun.setDepoStok(kaynakDepo, kaynakStok - miktar);
                        urun.setDepoStok(hedefDepo, urun.getDepoAdedi(hedefDepo) + miktar);
                    } else {
                        throw new IllegalArgumentException("Geçersiz stok hareketi türü.");
                    }

                    urunTablosu.ekle(urunId, urun);
                    StokHareketi sh = new StokHareketi(urunId, tur.toUpperCase(), miktar, kaynakDepo, hedefDepo);
                    stokHareketleri.add(sh);
                    verileriKaydet();

                    cevapGonder(exchange, 200, "application/json; charset=UTF-8", "{\"basarili\":true,\"yeniAdet\":" + urun.getAdet() + ",\"kaynakDepoAdedi\":" + urun.getDepoAdedi(kaynakDepo) + "}");
                } catch (Exception e) {
                    cevapGonder(exchange, 400, "application/json; charset=UTF-8", "{\"basarili\":false,\"hata\":\"" + escapeJson(e.getMessage()) + "\"}");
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

            verileriYukle();

            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < stokHareketleri.size(); i++) {
                StokHareketi sh = stokHareketleri.get(i);
                sb.append(String.format("{\"urunId\":%d,\"tur\":\"%s\",\"miktar\":%d,\"tarih\":\"%s\",\"kaynakDepoId\":%d,\"hedefDepoId\":%d}",
                        sh.getUrunId(), escapeJson(sh.getTur()), sh.getMiktar(), escapeJson(sh.getTarih()), sh.getKaynakDepoId(), sh.getHedefDepoId()));
                if (i < stokHareketleri.size() - 1) sb.append(",");
            }
            sb.append("]");
            cevapGonder(exchange, 200, "application/json; charset=UTF-8", sb.toString());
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
        return String.format(Locale.US,
                "{\"id\":%d,\"ad\":\"%s\",\"kategori\":\"%s\",\"fiyat\":%.2f,\"adet\":%d,\"kritikSeviye\":%d,\"depoId\":%d,\"depoStoklari\":%s,\"kritik\":%b}",
                u.getId(), escapeJson(u.getAd()), escapeJson(u.getKategori()), u.getFiyat(), u.getAdet(), u.getKritikSeviye(), u.getDepoId(), stokDagilimi, u.isKritikSeviyede());
    }

    private boolean depoVarMi(int depoId) {
        return depolar.stream().anyMatch(depo -> depo.getId() == depoId);
    }

    private void cevapGonder(HttpExchange exchange, int kod, String contentType, String yanit) throws IOException {
        byte[] bytes = yanit.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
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
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String satir;
            while ((satir = reader.readLine()) != null) {
                sb.append(satir);
            }
            return sb.toString();
        }
    }

    /**
     * Basit tek seviyeli JSON string ayrıştırıcı (Harici JSON kütüphanesi gerektirmez).
     */
    private Map<String, String> jsonNesnesiParcala(String json) {
        Map<String, String> sonuc = new HashMap<>();
        if (json == null || json.trim().isEmpty()) return sonuc;

        String temiz = json.trim();
        if (temiz.startsWith("{")) temiz = temiz.substring(1);
        if (temiz.endsWith("}")) temiz = temiz.substring(0, temiz.length() - 1);

        String[] ciftler = temiz.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
        for (String cift : ciftler) {
            String[] kv = cift.split(":(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
            if (kv.length == 2) {
                String anahtar = kv[0].trim().replaceAll("^\"|\"$", "");
                String deger = kv[1].trim().replaceAll("^\"|\"$", "");
                sonuc.put(anahtar, deger);
            }
        }
        return sonuc;
    }

    private Map<String, String> queryParcala(String query) {
        Map<String, String> sonuc = new HashMap<>();
        if (query == null) return sonuc;
        for (String param : query.split("&")) {
            String[] entry = param.split("=");
            if (entry.length > 1) {
                sonuc.put(entry[0], URLDecoder.decode(entry[1], StandardCharsets.UTF_8));
            }
        }
        return sonuc;
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
