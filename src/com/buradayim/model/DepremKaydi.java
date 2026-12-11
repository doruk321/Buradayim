package com.buradayim.model;

// Gelen deprem verisinin buyuklugune gore kalkis kararini veren sinif
public class DepremKaydi {
    public static final double ACIL_KALKIS_ESIGI = 5.0;

    private final String merkezUssu;
    private final double buyukluk;

    public DepremKaydi(String merkezUssu, double buyukluk, double enlem, double boylam) {
        if (merkezUssu == null || merkezUssu.trim().isEmpty()) {
            throw new IllegalArgumentException("Deprem merkez üssü boş olamaz.");
        }
        if (buyukluk < 0 || buyukluk > 10.0) {
            throw new IllegalArgumentException("Deprem büyüklüğü 0 ile 10 arasında olmalıdır.");
        }
        if (enlem < -90 || enlem > 90 || boylam < -180 || boylam > 180) {
            throw new IllegalArgumentException("Geçersiz deprem koordinatı!");
        }
        this.merkezUssu = merkezUssu.trim();
        this.buyukluk = buyukluk;
    }

    // Buyukluk 5.0 ve uzerindeyse tum drone filosunu kaldirir
    public boolean acilKalkisGerekliMi() {
        if (buyukluk >= ACIL_KALKIS_ESIGI) {
            return true;
        } else {
            return false;
        }
    }

    // Deprem siddetini siniflandirir
    public String siddetSinifi() {
        int basamak = (int) buyukluk;
        switch (basamak) {
            case 0:
            case 1:
            case 2:
                return "Mikro Sarsıntı (Hissedilmez)";
            case 3:
            case 4:
                return "Hafif Sarsıntı (Filo Beklemede)";
            case 5:
                return "Orta-Güçlü Deprem (Tam Filo Kalkışı)";
            default:
                return "Yıkıcı Deprem (Acil Hava Mesh Alarmı)";
        }
    }

    public String getMerkezUssu() { return merkezUssu; }
    public double getBuyukluk() { return buyukluk; }
}
