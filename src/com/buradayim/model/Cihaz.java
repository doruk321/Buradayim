package com.buradayim.model;

// Sahadaki tum cihazlarin ortak ozelliklerini tutan ana sinif
public class Cihaz {
    private final String id;
    private String ad;
    private int pilYuzdesi;
    private boolean aktifMi;

    public Cihaz(String id, String ad, int pilYuzdesi, boolean aktifMi) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Cihaz ID boş olamaz.");
        }
        if (ad == null || ad.trim().length() < 2) {
            throw new IllegalArgumentException("Cihaz adı en az 2 karakter olmalıdır.");
        }
        this.id = id.trim();
        this.ad = ad.trim();
        setPilYuzdesi(pilYuzdesi);
        this.aktifMi = aktifMi;
    }

    public String getId() {
        return id;
    }

    public String getAd() {
        return ad;
    }

    public int getPilYuzdesi() {
        return pilYuzdesi;
    }

    public void setPilYuzdesi(int pilYuzdesi) {
        if (pilYuzdesi < 0 || pilYuzdesi > 100) {
            throw new IllegalArgumentException("Pil yüzdesi 0 ile 100 arasında olmalıdır.");
        }
        this.pilYuzdesi = pilYuzdesi;
    }

    public boolean isAktifMi() {
        return aktifMi;
    }

    public void setAktifMi(boolean aktifMi) {
        this.aktifMi = aktifMi;
    }
}
