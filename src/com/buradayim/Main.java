package com.buradayim;

import com.buradayim.servis.SistemYoneticisi;
import com.buradayim.sunucu.WebSunucu;

import java.awt.Desktop;
import java.net.BindException;
import java.net.URI;

/**
 * Buradayım uygulaması başlangıç noktası.
 * Java OOP motorunu başlatır ve modern web arayüzünü tarayıcıda otomatik açar.
 */
public class Main {
    public static void main(String[] args) {
        SistemYoneticisi sistem = new SistemYoneticisi();
        int port = 8090;
        String adres = "http://localhost:" + port;

        try {
            WebSunucu sunucu = new WebSunucu(sistem, port);
            sunucu.baslat();

            System.out.println("==================================================");
            System.out.println("  Buradayim - Modern Web Arayuzu Calisiyor!");
            System.out.println("  Tarayici Adresi : " + adres);
            System.out.println("  Kapatmak icin bu pencereyi kapatabilirsiniz.");
            System.out.println("==================================================");

            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(new URI(adres));
            }
        } catch (BindException be) {
            System.out.println("[BILGI] Sunucu zaten calisiyor, tarayici aciliyor: " + adres);
            try {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().browse(new URI(adres));
                }
            } catch (Exception ignored) {
            }
        } catch (Exception ex) {
            System.err.println("Sunucu baslatilamadi: " + ex.getMessage());
        }
    }
}
