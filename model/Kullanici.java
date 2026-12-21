package model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Kullanici varlık (entity) sınıfı.
 * Web arayüzü giriş ve üyelik işlemlerinde TC Kimlik No, ad/soyad ve
 * tuzlanmış (salted) SHA-256 şifre özetini saklar.
 */
public class Kullanici {
    private static final DateTimeFormatter TARIH_FORMATI = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final SecureRandom RANDOM = new SecureRandom();

    private String tcKimlik;
    private String adSoyad;
    private String sifreHash; // format: saltHex:sha256Hex
    private String kayitTarihi;

    public Kullanici() {
    }

    public Kullanici(String tcKimlik, String adSoyad, String sifreHash, String kayitTarihi) {
        this.tcKimlik = tcKimlik;
        this.adSoyad = adSoyad;
        this.sifreHash = sifreHash;
        this.kayitTarihi = kayitTarihi;
    }

    /**
     * Yeni üyelik için ham şifreyi otomatik tuzlayıp özetleyerek Kullanici oluşturur.
     */
    public static Kullanici yeniOlustur(String tcKimlik, String adSoyad, String hamSifre) {
        String simdi = LocalDateTime.now().format(TARIH_FORMATI);
        return new Kullanici(tcKimlik, adSoyad, sifreHashle(hamSifre), simdi);
    }

    public static boolean tcGecerliMi(String tc) {
        return tc != null && tc.matches("^[1-9][0-9]{9}[02468]$");
    }

    public static String sifreHashle(String hamSifre) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        String saltHex = HexFormat.of().formatHex(salt);
        String ozetHex = sha256Hex(saltHex + ":" + hamSifre);
        return saltHex + ":" + ozetHex;
    }

    public boolean sifreDogrula(String hamSifre) {
        if (hamSifre == null || sifreHash == null || !sifreHash.contains(":")) {
            return false;
        }
        String[] parcalar = sifreHash.split(":", 2);
        String beklenen = sha256Hex(parcalar[0] + ":" + hamSifre);
        return MessageDigest.isEqual(
                beklenen.getBytes(StandardCharsets.UTF_8),
                parcalar[1].getBytes(StandardCharsets.UTF_8)
        );
    }

    private static String sha256Hex(String metin) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] ozet = md.digest(metin.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(ozet);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 algoritması bulunamadı.", e);
        }
    }

    // --- Getter ve Setter Metotları ---

    public String getTcKimlik() {
        return tcKimlik;
    }

    public void setTcKimlik(String tcKimlik) {
        this.tcKimlik = tcKimlik;
    }

    public String getAdSoyad() {
        return adSoyad;
    }

    public void setAdSoyad(String adSoyad) {
        this.adSoyad = adSoyad;
    }

    public String getSifreHash() {
        return sifreHash;
    }

    public void setSifreHash(String sifreHash) {
        this.sifreHash = sifreHash;
    }

    public String getKayitTarihi() {
        return kayitTarihi;
    }

    public void setKayitTarihi(String kayitTarihi) {
        this.kayitTarihi = kayitTarihi;
    }

    // --- CSV Yardımcıları ---

    public String toCSV() {
        return tcKimlik + "," + adSoyad + "," + sifreHash + "," + kayitTarihi;
    }

    public static Kullanici fromCSV(String csvSatir) {
        if (csvSatir == null || csvSatir.trim().isEmpty()) {
            return null;
        }
        String[] parcalar = csvSatir.split(",", -1);
        if (parcalar.length < 4) {
            throw new IllegalArgumentException("Geçersiz Kullanici CSV satırı: " + csvSatir);
        }
        if (parcalar[0].trim().equalsIgnoreCase("tcKimlik")) {
            return null;
        }
        String tc = parcalar[0].trim();
        String ad = parcalar[1].trim();
        String hash = parcalar[2].trim();
        String tarih = parcalar[3].trim();
        return new Kullanici(tc, ad, hash, tarih);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Kullanici that = (Kullanici) o;
        return Objects.equals(tcKimlik, that.tcKimlik);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tcKimlik);
    }
}
