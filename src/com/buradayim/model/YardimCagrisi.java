package com.buradayim.model;

import java.time.LocalTime;

// Vatandasin gonderdigi acil durum konum ve saglik bildirimi sinifi
public class YardimCagrisi {

    private final String takipKodu;
    private final String vatandasAdi;
    private final int yas;
    private final String kanGrubu;
    private final String saglikNotu;
    private final double enlem;
    private final double boylam;
    private final String acikAdres;
    private final int katNo;
    private final String aciklama;
    private final String saat;
    private String sinyalDurumu; // "Sinyal Aranıyor", "GPS Sinyali Görüldü", "Ekip Yönlendirildi"
    private String yakalayanDroneAdi;

    public YardimCagrisi(String takipKodu, String vatandasAdi, int yas, String kanGrubu, String saglikNotu,
                         double enlem, double boylam, String acikAdres, int katNo, String aciklama,
                         String sinyalDurumu, String yakalayanDroneAdi) {
        if (vatandasAdi == null || vatandasAdi.trim().length() < 2) {
            throw new IllegalArgumentException("Ad Soyad en az 2 karakter olmalıdır.");
        }
        if (yas < 0 || yas > 120) {
            throw new IllegalArgumentException("Yaş bilgisi 0 ile 120 arasında olmalıdır.");
        }
        if (enlem < -90 || enlem > 90 || boylam < -180 || boylam > 180) {
            throw new IllegalArgumentException("Geçersiz GPS koordinatı!");
        }
        if (katNo < -5 || katNo > 50) {
            throw new IllegalArgumentException("Kat numarası -5 ile 50 arasında olmalıdır.");
        }
        this.takipKodu = takipKodu;
        this.vatandasAdi = vatandasAdi.trim();
        this.yas = yas;
        this.kanGrubu = (kanGrubu == null || kanGrubu.trim().isEmpty()) ? "Bilinmiyor" : kanGrubu.trim();
        this.saglikNotu = (saglikNotu == null || saglikNotu.trim().isEmpty()) ? "Yok" : saglikNotu.trim();
        this.enlem = enlem;
        this.boylam = boylam;
        this.acikAdres = (acikAdres == null || acikAdres.trim().isEmpty())
                ? "GPS Noktası (" + koordinatMetni() + ")"
                : acikAdres.trim();
        this.katNo = katNo;
        this.aciklama = (aciklama == null || aciklama.trim().isEmpty()) ? "Acil konum bildirimi" : aciklama.trim();
        this.sinyalDurumu = sinyalDurumu;
        this.yakalayanDroneAdi = (yakalayanDroneAdi == null) ? "-" : yakalayanDroneAdi;
        String hamSaat = LocalTime.now().toString();
        this.saat = hamSaat.length() >= 8 ? hamSaat.substring(0, 8) : hamSaat;
    }

    public String katMetni() {
        if (katNo < 0) {
            return "Bodrum (" + katNo + ")";
        } else if (katNo == 0) {
            return "Zemin Kat";
        } else {
            return katNo + ". Kat";
        }
    }

    public String vatandasPozitifMesaji() {
        if ("Ekip Yönlendirildi".equals(sinyalDurumu)) {
            return "GPS sinyaliniz doğrulandı ve kurtarma ekibi bulunduğunuz adrese yönlendirildi. En yakın zamanda yanınızdayız, lütfen sakin kalın.";
        } else if ("GPS Sinyali Görüldü".equals(sinyalDurumu)) {
            return "GPS sinyaliniz görüldü! Konumunuz, kat ve sağlık bilgileriniz kurtarma merkezine ulaştı, en yakın zamanda yanınıza geliyoruz.";
        } else {
            return "Sinyaliniz yayına alındı. Şehir üzerindeki Baz-Drone ağımız bölgenizi tarıyor; sinyal yakalandığı anda merkeze iletilecek.";
        }
    }

    public String koordinatMetni() {
        double yuvarlaEnlem = Math.round(enlem * 100000.0) / 100000.0;
        double yuvarlaBoylam = Math.round(boylam * 100000.0) / 100000.0;
        return yuvarlaEnlem + ", " + yuvarlaBoylam;
    }

    public String getTakipKodu() { return takipKodu; }
    public String getVatandasAdi() { return vatandasAdi; }
    public int getYas() { return yas; }
    public String getKanGrubu() { return kanGrubu; }
    public String getSaglikNotu() { return saglikNotu; }
    public double getEnlem() { return enlem; }
    public double getBoylam() { return boylam; }
    public String getAcikAdres() { return acikAdres; }
    public String getAciklama() { return aciklama; }
    public String getSaat() { return saat; }
    public String getSinyalDurumu() { return sinyalDurumu; }
    public String getYakalayanDroneAdi() { return yakalayanDroneAdi; }

    public void setSinyalDurumu(String sinyalDurumu) { this.sinyalDurumu = sinyalDurumu; }
    public void setYakalayanDroneAdi(String yakalayanDroneAdi) { this.yakalayanDroneAdi = yakalayanDroneAdi; }
}
