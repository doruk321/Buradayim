package com.buradayim.model;

// Cihaz sinifindan turetilmis, harita uzerinde hareket eden baz istasyonu dronu
public class BazDrone extends Cihaz {
    // Tek bir drone'un sinyal yakalama yarıçapı (~3.0 km)
    public static final double KAPSAMA_DERECE = 0.028;
    // İki drone'un birbirine bağlanıp şehir Mesh ağı kurma mesafesi (~7.5 km)
    public static final double MESH_BAGLANTI_DERECE = 0.072;

    private double enlem;
    private double boylam;
    private double hizEnlem;
    private double hizBoylam;

    public BazDrone(String id, String ad, int pilYuzdesi, boolean aktifMi,
                    double enlem, double boylam, double hizEnlem, double hizBoylam) {
        super(id, ad, pilYuzdesi, aktifMi);
        konumAyarla(enlem, boylam);
        this.hizEnlem = hizEnlem;
        this.hizBoylam = hizBoylam;
    }

    public void konumAyarla(double enlem, double boylam) {
        if (enlem < -90 || enlem > 90 || boylam < -180 || boylam > 180) {
            throw new IllegalArgumentException("Geçersiz GPS koordinatı!");
        }
        this.enlem = enlem;
        this.boylam = boylam;
    }

    /**
     * Simülasyon çalışırken drone'u şehir sınırları içinde hareket ettirir.
     */
    public void hareketEt(double minEnlem, double maxEnlem, double minBoylam, double maxBoylam) {
        if (!isAktifMi() || getPilYuzdesi() <= 0) {
            return;
        }
        this.enlem += this.hizEnlem;
        this.boylam += this.hizBoylam;

        if (this.enlem <= minEnlem) {
            this.enlem = minEnlem;
            this.hizEnlem = Math.abs(this.hizEnlem);
        } else if (this.enlem >= maxEnlem) {
            this.enlem = maxEnlem;
            this.hizEnlem = -Math.abs(this.hizEnlem);
        }

        if (this.boylam <= minBoylam) {
            this.boylam = minBoylam;
            this.hizBoylam = Math.abs(this.hizBoylam);
        } else if (this.boylam >= maxBoylam) {
            this.boylam = maxBoylam;
            this.hizBoylam = -Math.abs(this.hizBoylam);
        }
    }

    public boolean kapsamaAlanindaMi(double hedefEnlem, double hedefBoylam) {
        if (!isAktifMi() || getPilYuzdesi() <= 0) {
            return false;
        }
        double enlemFarki = Math.abs(this.enlem - hedefEnlem);
        double boylamFarki = Math.abs(this.boylam - hedefBoylam);
        return enlemFarki <= KAPSAMA_DERECE && boylamFarki <= KAPSAMA_DERECE;
    }

    public boolean komsuMeshBagliMi(BazDrone diger) {
        if (diger == null || !this.isAktifMi() || !diger.isAktifMi() || this.getId().equals(diger.getId())) {
            return false;
        }
        double enlemFarki = Math.abs(this.enlem - diger.enlem);
        double boylamFarki = Math.abs(this.boylam - diger.boylam);
        return enlemFarki <= MESH_BAGLANTI_DERECE && boylamFarki <= MESH_BAGLANTI_DERECE;
    }

    public void pilHarca(int miktar) {
        if (miktar < 0) {
            throw new IllegalArgumentException("Harcanan pil negatif olamaz.");
        }
        int yeniPil = getPilYuzdesi() - miktar;
        if (yeniPil < 0) yeniPil = 0;
        setPilYuzdesi(yeniPil);
    }

    public void sarjEt(double merkezEnlem, double merkezBoylam) {
        setPilYuzdesi(100);
        setAktifMi(false);
        konumAyarla(merkezEnlem, merkezBoylam);
    }

    public boolean kritikPilMi() {
        return getPilYuzdesi() <= 20;
    }

    public double getEnlem() { return enlem; }
    public double getBoylam() { return boylam; }

    public String koordinatMetni() {
        double yuvarlaEnlem = Math.round(enlem * 10000.0) / 10000.0;
        double yuvarlaBoylam = Math.round(boylam * 10000.0) / 10000.0;
        return yuvarlaEnlem + ", " + yuvarlaBoylam;
    }
}
