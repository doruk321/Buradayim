package com.buradayim.model;

// Kullanici sinifindan kalitim alan ve saglik bilgilerini tutan vatandas sinifi
public class Vatandas extends Kullanici {
    private final int yas;
    private final String kanGrubu;
    private final String saglikNotu;

    public Vatandas(String kullaniciAdi, String sifre, String adSoyad,
                    int yas, String kanGrubu, String saglikNotu) {
        super(kullaniciAdi, sifre, adSoyad);
        if (yas < 1 || yas > 120) {
            throw new IllegalArgumentException("Yaş 1 ile 120 arasında olmalıdır.");
        }
        if (kanGrubu == null || kanGrubu.trim().isEmpty()) {
            throw new IllegalArgumentException("Lütfen kan grubunuzu seçin.");
        }
        this.yas = yas;
        this.kanGrubu = kanGrubu.trim();
        this.saglikNotu = (saglikNotu == null || saglikNotu.trim().isEmpty())
                ? "Belirtilmedi"
                : saglikNotu.trim();
    }

    public int getYas() { return yas; }
    public String getKanGrubu() { return kanGrubu; }
    public String getSaglikNotu() { return saglikNotu; }
}
