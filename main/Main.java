package main;

/**
 * DataWatchers Uygulaması Giriş Noktası.
 */
public class Main {
    public static void main(String[] args) {
        // Konsol UTF-8 desteği
        try {
            System.setOut(new java.io.PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }

        Menu menu = new Menu();
        menu.calistir();
    }
}
