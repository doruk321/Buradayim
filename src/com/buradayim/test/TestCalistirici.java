package com.buradayim.test;

import com.buradayim.model.BazDrone;
import com.buradayim.model.Vatandas;
import com.buradayim.model.YardimCagrisi;
import com.buradayim.servis.SistemYoneticisi;

// Projenin temel kurallarini ve hata yonetimini kontrol eden test sinifi
public class TestCalistirici {

    public static void main(String[] args) {
        int toplam = 7;
        int basarili = 0;

        System.out.println("=======================================================");
        System.out.println("  Buradayim - OOP, Kimlik ve Mesh Testleri");
        System.out.println("=======================================================");

        // 1) Yetkili giris testi
        SistemYoneticisi s1 = new SistemYoneticisi();
        if (s1.yetkiliKimlikDogruMu("admin", "12345")
                && !s1.yetkiliKimlikDogruMu("admin", "0000")
                && !s1.yetkiliKimlikDogruMu("misafir", "12345")) {
            basarili++;
            System.out.println("[OK] 1) Yetkili girisi (admin / 12345) dogrulandi");
        } else {
            System.out.println("[HATA] 1) Yetkili giris testi basarisiz");
        }

        // 2) Vatandas kayit ve giris testi
        SistemYoneticisi s2 = new SistemYoneticisi();
        Vatandas yeni = s2.vatandasKayitOl("doruk34", "sifre123", "Doruk Ulas Yildiz",
                "20", "0 Rh+", "Toz alerjisi");
        Vatandas giris = s2.vatandasGirisYap("doruk34", "sifre123");
        if (yeni.getYas() == 20 && "0 Rh+".equals(yeni.getKanGrubu()) && giris != null) {
            basarili++;
            System.out.println("[OK] 2) Vatandas kayit (yas, kan grubu, saglik notu) ve giris calisti");
        } else {
            System.out.println("[HATA] 2) Vatandas kayit/giris testi basarisiz");
        }

        // 3) Yasa harf girildiginde try-catch testi
        SistemYoneticisi s3 = new SistemYoneticisi();
        boolean yasHatasiYakalandi = false;
        try {
            s3.vatandasKayitOl("ali1", "1234", "Ali Kaya", "yirmi", "A Rh+", "");
        } catch (IllegalArgumentException ex) {
            yasHatasiYakalandi = true;
        }
        if (yasHatasiYakalandi) {
            basarili++;
            System.out.println("[OK] 3) Yasa harf girildiginde try-catch hatayi yakaladi");
        } else {
            System.out.println("[HATA] 3) Yas hata testi basarisiz");
        }

        // 4) Deprem yokken bildirim engeli ve drone yakalama testi
        SistemYoneticisi s4 = new SistemYoneticisi();
        boolean depremYokEngellendi = false;
        try {
            s4.cagriEkle("Doruk Ulas Yildiz", 20, "0 Rh+", "Yok",
                    41.0620, 29.2480, "Sancaktepe, Istanbul", 2, "Yardim");
        } catch (IllegalArgumentException ex) {
            depremYokEngellendi = true;
        }

        s4.sismikDepremBildir("Marmara Denizi - Istanbul", 5.4, 40.92, 28.98);
        YardimCagrisi gizli = s4.cagriEkle("Doruk Ulas Yildiz", 20, "0 Rh+", "Yok",
                41.0620, 29.2480, "Sancaktepe, Istanbul", 2, "Yardim");
        for (int i = 0; i < 40; i++) {
            s4.simulasyonAdimiIlerlet();
            if (SistemYoneticisi.DURUM_GORULDU.equals(gizli.getSinyalDurumu())) {
                break;
            }
        }
        if (depremYokEngellendi
                && SistemYoneticisi.DURUM_GORULDU.equals(gizli.getSinyalDurumu())
                && s4.getMerkezeDusenCagrilar().contains(gizli)) {
            basarili++;
            System.out.println("[OK] 4) Deprem yokken engellendi; drone kalkinca sinyal yakalandi");
        } else {
            System.out.println("[HATA] 4) Deprem/drone yakalama testi basarisiz");
        }

        // 5) 18 Drone ve Mesh baglanti testi
        SistemYoneticisi s5 = new SistemYoneticisi();
        s5.simulasyonuBaslat();
        if (s5.getDronelar().size() == 18 && s5.aktifDroneSayisi() == 16 && s5.aktifMeshBaglantiSayisi() >= 10) {
            basarili++;
            System.out.println("[OK] 5) 18 Drone Istanbul Mesh agi dogrulandi");
        } else {
            System.out.println("[HATA] 5) Mesh agi testi basarisiz");
        }

        // 6) Kritik pil ve yedek drone (DR-17) testi
        SistemYoneticisi s6 = new SistemYoneticisi();
        s6.simulasyonuBaslat();
        BazDrone dr1 = s6.droneBul("DR-01");
        s6.dronePilTuketimiSimuleEt("DR-01", 85);
        BazDrone yedek17 = s6.droneBul("DR-17");
        if (!dr1.isAktifMi() && yedek17.isAktifMi()) {
            basarili++;
            System.out.println("[OK] 6) Pil <= %20 olunca yedek DR-17 otomatik devreye girdi");
        } else {
            System.out.println("[HATA] 6) Yedek drone testi basarisiz");
        }

        // 7) Kat ve GPS hatali veri testi
        SistemYoneticisi s7 = new SistemYoneticisi();
        s7.simulasyonuBaslat();
        boolean katHatasi = false;
        boolean gpsHatasi = false;
        try {
            s7.cagriEkleMetinle("Murat", "30", "B Rh+", "", "41.0100", "29.0500",
                    "Kadikoy", "ikinci kat", "Test");
        } catch (IllegalArgumentException ex) {
            katHatasi = true;
        }
        try {
            s7.cagriEkle("Caner", 25, "A Rh+", "", 140.0, 29.0, "Adres", 1, "");
        } catch (IllegalArgumentException ex) {
            gpsHatasi = true;
        }
        if (katHatasi && gpsHatasi) {
            basarili++;
            System.out.println("[OK] 7) Hatali kat metni ve gecersiz GPS try-catch ile yakalandi");
        } else {
            System.out.println("[HATA] 7) Kat/GPS hata testi basarisiz");
        }

        System.out.println("-------------------------------------------------------");
        System.out.println("Sonuc: " + basarili + " / " + toplam + " test basarili.");
        if (basarili != toplam) {
            System.exit(1);
        }
    }
}
