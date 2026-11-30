package main;

/**
 * Konsol arayüzü için ANSI renk ve biçimlendirme sabitleri.
 */
public class Renk {
    // Biçimlendirme Sıfırlama
    public static final String SIFIRLA = "\u001B[0m";

    // Yazı Tipleri
    public static final String KALIN = "\u001B[1m";
    public static final String SILIK = "\u001B[2m";
    public static final String ALTI_CIZILI = "\u001B[4m";

    // Standart Renkler
    public static final String SIYAH = "\u001B[30m";
    public static final String KIRMIZI = "\u001B[31m";
    public static final String YESIL = "\u001B[32m";
    public static final String SARI = "\u001B[33m";
    public static final String MAVI = "\u001B[34m";
    public static final String MOR = "\u001B[35m";
    public static final String CYAN = "\u001B[36m";
    public static final String BEYAZ = "\u001B[37m";

    // Kalın (Parlak) Renkler
    public static final String PARLAK_KIRMIZI = "\u001B[1;31m";
    public static final String PARLAK_YESIL = "\u001B[1;32m";
    public static final String PARLAK_SARI = "\u001B[1;33m";
    public static final String PARLAK_MAVI = "\u001B[1;34m";
    public static final String PARLAK_MOR = "\u001B[1;35m";
    public static final String PARLAK_CYAN = "\u001B[1;36m";
    public static final String PARLAK_BEYAZ = "\u001B[1;37m";

    // Arka Plan Renkleri
    public static final String BG_CYAN = "\u001B[46m";
    public static final String BG_SIYAH = "\u001B[40m";
}
