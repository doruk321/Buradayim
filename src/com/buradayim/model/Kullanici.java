package com.buradayim.model;

// Kullanicilarin ortak giris bilgilerini tutan ust sinif
public class Kullanici {
    private final String kullaniciAdi;
    private final String sifre;
    private final String adSoyad;

    public Kullanici(String kullaniciAdi, String sifre, String adSoyad) {
        if (kullaniciAdi == null || kullaniciAdi.trim().length() < 3) {
            throw new IllegalArgumentException("Kullanıcı adı en az 3 karakter olmalıdır.");
        }
        if (sifre == null || sifre.trim().length() < 4) {
            throw new IllegalArgumentException("Şifre en az 4 karakter olmalıdır.");
        }
        if (adSoyad == null || adSoyad.trim().length() < 2) {
            throw new IllegalArgumentException("Ad Soyad en az 2 karakter olmalıdır.");
        }
        this.kullaniciAdi = kullaniciAdi.trim();
        this.sifre = sifre.trim();
        this.adSoyad = adSoyad.trim();
    }

    public boolean sifreDogrula(String girilenSifre) {
        return this.sifre.equals(girilenSifre);
    }

    public String getKullaniciAdi() { return kullaniciAdi; }
    public String getAdSoyad() { return adSoyad; }
}
