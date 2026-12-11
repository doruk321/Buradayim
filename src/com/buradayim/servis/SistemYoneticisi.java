package com.buradayim.servis;

import com.buradayim.model.BazDrone;
import com.buradayim.model.DepremKaydi;
import com.buradayim.model.Vatandas;
import com.buradayim.model.YardimCagrisi;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// Tum kullanicilari, 18 dronu ve acil cagrilari yoneten ana servis sinifi
public class SistemYoneticisi {
    public static final String DURUM_ARANIYOR = "Sinyal Aranıyor";
    public static final String DURUM_GORULDU = "GPS Sinyali Görüldü";
    public static final String DURUM_EKIP_YOLDA = "Ekip Yönlendirildi";

    // Yetkili Giriş Bilgileri
    public static final String YETKILI_ID = "admin";
    public static final String YETKILI_PW = "12345";

    // İstanbul Tarama Sınırları (Avrupa + Anadolu Yakası)
    private double minEnlem = 40.9550;
    private double maxEnlem = 41.0750;
    private double minBoylam = 28.9800;
    private double maxBoylam = 29.2650;
    private final double merkezEnlem = 41.0100;
    private final double merkezBoylam = 29.1250;

    private final List<Vatandas> kayitliVatandaslar = new ArrayList<>();
    private final List<BazDrone> dronelar = new ArrayList<>();
    private final List<YardimCagrisi> sahadakiGizliSinyaller = new ArrayList<>();
    private final List<YardimCagrisi> merkezeDusenCagrilar = new ArrayList<>();
    private final List<String> islemGecmisi = new ArrayList<>();

    private int adimSayaci = 0;
    private int cagriSayaci = 100;
    private boolean simulasyonAktif = false;

    public SistemYoneticisi() {
        ornekKullanicilariOlustur();
        sehirMeshFilosunuOlustur();
    }

    private void ornekKullanicilariOlustur() {
        kayitliVatandaslar.add(new Vatandas("ayse", "1234", "Ayşe Demir", 28, "A Rh+", "Astım ilaçları kullanıyor"));
    }

    private void sehirMeshFilosunuOlustur() {
        // Başlangıçta 16 tarayıcı + 2 nöbetçi yedek = 18 Baz-Drone istasyonda hazır bekler (deprem yoksa uçmaz)
        int sayac = 1;
        for (int satir = 0; satir < 4; satir++) {
            for (int sutun = 0; sutun < 4; sutun++) {
                double lat = 40.9700 + satir * 0.0300;
                double lon = 29.0100 + sutun * 0.0720;
                double vLat = ((satir + sutun) % 2 == 0 ? 1 : -1) * 0.0048;
                double vLon = (satir % 2 == 0 ? 1 : -1) * 0.0068;

                String id = (sayac < 10 ? "DR-0" : "DR-") + sayac;
                dronelar.add(new BazDrone(id, "Mesh-Drone " + sayac, 100, false,
                        lat, lon, vLat, vLon));
                sayac++;
            }
        }

        // 2 Merkez Nöbetçi Yedek Drone
        dronelar.add(new BazDrone("DR-17", "Yedek-Drone 17", 100, false,
                merkezEnlem, merkezBoylam, 0.0050, 0.0065));
        dronelar.add(new BazDrone("DR-18", "Yedek-Drone 18", 100, false,
                merkezEnlem, merkezBoylam, -0.0050, 0.0065));

        logEkle("Sistem beklemede: 18 Baz-Drone istasyonda %100 şarjla hazır (Mw 5.0+ depremde kalkar).");
    }

    // Kullanici kayit ve giris islemleri

    public boolean yetkiliKimlikDogruMu(String kullaniciAdi, String sifre) {
        if (kullaniciAdi == null || sifre == null) return false;
        return YETKILI_ID.equals(kullaniciAdi.trim()) && YETKILI_PW.equals(sifre.trim());
    }

    public synchronized Vatandas vatandasKayitOl(String kullaniciAdi, String sifre, String adSoyad,
                                                 String yasMetni, String kanGrubu, String saglikNotu) {
        if (kullaniciAdi == null || kullaniciAdi.trim().isEmpty()) {
            throw new IllegalArgumentException("Kullanıcı adı boş bırakılamaz.");
        }
        String temizId = kullaniciAdi.trim();
        if (YETKILI_ID.equalsIgnoreCase(temizId)) {
            throw new IllegalArgumentException("Bu kullanıcı adı sistem yetkilisine ayrılmıştır.");
        }

        for (Vatandas mevcut : kayitliVatandaslar) {
            if (mevcut.getKullaniciAdi().equalsIgnoreCase(temizId)) {
                throw new IllegalArgumentException("Bu kullanıcı adı zaten kayıtlı.");
            }
        }

        int yas;
        try {
            yas = Integer.parseInt(yasMetni.trim());
        } catch (Exception ex) {
            throw new IllegalArgumentException("Yaş alanı sadece rakam olmalıdır! (Örn: 22)");
        }

        Vatandas yeni = new Vatandas(temizId, sifre, adSoyad, yas, kanGrubu, saglikNotu);
        kayitliVatandaslar.add(yeni);
        logEkle("Yeni vatandaş profili oluşturuldu: " + yeni.getAdSoyad() + " (" + yeni.getKanGrubu() + ")");
        return yeni;
    }

    public synchronized Vatandas vatandasGirisYap(String kullaniciAdi, String sifre) {
        if (kullaniciAdi == null || sifre == null) return null;
        String temizId = kullaniciAdi.trim();
        for (Vatandas v : kayitliVatandaslar) {
            if (v.getKullaniciAdi().equalsIgnoreCase(temizId) && v.sifreDogrula(sifre.trim())) {
                return v;
            }
        }
        return null;
    }

    // Hareketli drone taramasi ve acil cagri islemleri

    public synchronized void simulasyonuBaslat() {
        simulasyonAktif = true;
        int aktiflenen = 0;
        for (int i = 0; i < dronelar.size(); i++) {
            BazDrone d = dronelar.get(i);
            if (i < 16 && d.getPilYuzdesi() > 20) {
                d.setAktifMi(true);
                aktiflenen++;
            }
        }
        logEkle("ACİL KALKIŞ: İstanbul Mesh filosu havalandı (" + aktiflenen + " aktif tarayıcı drone).");
        sahadakiGizliSinyalleriTara();
    }

    public synchronized void simulasyonuDurdur() {
        simulasyonAktif = false;
        for (BazDrone d : dronelar) {
            d.setAktifMi(false);
        }
        logEkle("FİLO İSTASYONA DÖNDÜ: Tüm dronelar bekleme moduna alındı.");
    }

    public synchronized boolean isSimulasyonAktif() {
        return simulasyonAktif;
    }

    public synchronized String sismikDepremBildir(String merkezUssu, double buyukluk, double enlem, double boylam) {
        DepremKaydi kayit = new DepremKaydi(merkezUssu, buyukluk, enlem, boylam);
        if (kayit.acilKalkisGerekliMi()) {
            simulasyonuBaslat();
            String bilgi = "ACİL DURUM (Mw " + kayit.getBuyukluk() + " — " + kayit.getMerkezUssu()
                    + " · " + kayit.siddetSinifi() + "): Tüm İstanbul Mesh filosu kaldırıldı!";
            logEkle(bilgi);
            return bilgi;
        } else {
            String bilgi = "Sismik İzleme (Mw " + kayit.getBuyukluk() + " — " + kayit.getMerkezUssu()
                    + " · " + kayit.siddetSinifi() + "): Eşik (< 5.0) altında, filo istasyonda bekliyor.";
            logEkle(bilgi);
            return bilgi;
        }
    }

    public synchronized void simulasyonAdimiIlerlet() {
        if (!simulasyonAktif) return;
        adimSayaci++;
        for (BazDrone d : dronelar) {
            if (d.isAktifMi()) {
                d.hareketEt(minEnlem, maxEnlem, minBoylam, maxBoylam);
                if (adimSayaci % 12 == 0) {
                    d.pilHarca(1);
                    kritikPilKontrolEt(d);
                }
            }
        }
        sahadakiGizliSinyalleriTara();
    }

    public synchronized YardimCagrisi cagriEkle(String adSoyad, int yas, String kanGrubu, String saglikNotu,
                                                double enlem, double boylam, String acikAdres,
                                                int katNo, String aciklama) {
        if (!simulasyonAktif) {
            throw new IllegalArgumentException("Şu an aktif bir deprem alarmı yok; acil durum bildirimi yalnızca Mw 5.0+ depremde açılır.");
        }
        sinirlariGerekirseGenislet(enlem, boylam);
        cagriSayaci++;
        String kod = "BRD-" + cagriSayaci;

        BazDrone yakalayan = kapsayanDroneBul(enlem, boylam);
        if (yakalayan != null) {
            YardimCagrisi yeni = new YardimCagrisi(kod, adSoyad, yas, kanGrubu, saglikNotu,
                    enlem, boylam, acikAdres, katNo, aciklama, DURUM_GORULDU, yakalayan.getAd());
            merkezeDusenCagrilar.add(0, yeni);
            logEkle("SİNYAL YAKALANDI: " + yakalayan.getAd() + " -> " + kod + " (" + yeni.getVatandasAdi()
                    + ", Kan: " + yeni.getKanGrubu() + ") merkeze iletti!");
            return yeni;
        } else {
            YardimCagrisi gizli = new YardimCagrisi(kod, adSoyad, yas, kanGrubu, saglikNotu,
                    enlem, boylam, acikAdres, katNo, aciklama, DURUM_ARANIYOR, "-");
            sahadakiGizliSinyaller.add(gizli);
            return gizli;
        }
    }

    public synchronized YardimCagrisi cagriEkleMetinle(String adSoyad, String yasMetni, String kanGrubu,
                                                       String saglikNotu, String enlemMetni, String boylamMetni,
                                                       String acikAdres, String katMetni, String aciklama) {
        int yas = 0;
        if (yasMetni != null && !yasMetni.trim().isEmpty()) {
            try {
                yas = Integer.parseInt(yasMetni.trim());
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Yaş bilgisi sadece sayı olmalıdır!");
            }
        }

        double enlem;
        double boylam;
        try {
            enlem = Double.parseDouble(enlemMetni.trim().replace(',', '.'));
            boylam = Double.parseDouble(boylamMetni.trim().replace(',', '.'));
        } catch (Exception ex) {
            throw new IllegalArgumentException("Geçerli bir GPS koordinatı alınamadı!");
        }

        int katNo;
        try {
            katNo = Integer.parseInt(katMetni.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Kat bilgisi sadece tam sayı olmalıdır! (Örn: -1, 0, 2)");
        }

        return cagriEkle(adSoyad, yas, kanGrubu, saglikNotu, enlem, boylam, acikAdres, katNo, aciklama);
    }

    private void sinirlariGerekirseGenislet(double enlem, double boylam) {
        if (enlem < minEnlem) minEnlem = enlem - 0.015;
        if (enlem > maxEnlem) maxEnlem = enlem + 0.015;
        if (boylam < minBoylam) minBoylam = boylam - 0.015;
        if (boylam > maxBoylam) maxBoylam = boylam + 0.015;
    }

    public synchronized BazDrone kapsayanDroneBul(double enlem, double boylam) {
        for (BazDrone d : dronelar) {
            if (d.kapsamaAlanindaMi(enlem, boylam)) return d;
        }
        return null;
    }

    public synchronized int sahadakiGizliSinyalleriTara() {
        int yeniYakalanan = 0;
        for (int i = sahadakiGizliSinyaller.size() - 1; i >= 0; i--) {
            YardimCagrisi gizli = sahadakiGizliSinyaller.get(i);
            BazDrone yakalayan = kapsayanDroneBul(gizli.getEnlem(), gizli.getBoylam());
            if (yakalayan != null) {
                gizli.setSinyalDurumu(DURUM_GORULDU);
                gizli.setYakalayanDroneAdi(yakalayan.getAd());
                sahadakiGizliSinyaller.remove(i);
                merkezeDusenCagrilar.add(0, gizli);
                yeniYakalanan++;
                logEkle("YENİ İHBAR DÜŞTÜ: " + yakalayan.getAd() + " devriyede " + gizli.getTakipKodu()
                        + " (" + gizli.getVatandasAdi() + ", " + gizli.getKanGrubu() + ") sinyalini yakaladı!");
            }
        }
        return yeniYakalanan;
    }

    public synchronized String dronePilTuketimiSimuleEt(String droneId, int miktar) {
        BazDrone d = droneBul(droneId);
        if (d == null) throw new IllegalArgumentException("Drone bulunamadı.");
        d.pilHarca(miktar);
        String uyari = kritikPilKontrolEt(d);
        return uyari != null ? uyari : (d.getAd() + " pil seviyesi: %" + d.getPilYuzdesi());
    }

    private String kritikPilKontrolEt(BazDrone d) {
        if (!d.kritikPilMi() || !d.isAktifMi()) return null;

        double eskiEnlem = d.getEnlem();
        double eskiBoylam = d.getBoylam();
        d.setAktifMi(false);
        d.konumAyarla(merkezEnlem, merkezBoylam);
        logEkle("KRİTİK PİL: " + d.getAd() + " (%" + d.getPilYuzdesi() + ") merkeze şarja döndü.");

        for (BazDrone yedek : dronelar) {
            if (!yedek.isAktifMi() && !yedek.getId().equals(d.getId()) && yedek.getPilYuzdesi() >= 50) {
                yedek.konumAyarla(eskiEnlem, eskiBoylam);
                yedek.setAktifMi(true);
                String msg = "OTOMATİK YEDEK: " + yedek.getAd() + " görevi devraldı!";
                logEkle(msg);
                return msg;
            }
        }
        return "UYARI: Hazırda yedek drone kalmadı!";
    }

    public synchronized void droneSarjEt(String droneId) {
        BazDrone d = droneBul(droneId);
        if (d != null) {
            d.sarjEt(merkezEnlem, merkezBoylam);
            logEkle(d.getAd() + " %100 şarj edildi ve yedek olarak hazır.");
        }
    }

    public synchronized void ekipYonlendirildiIsaretle(String takipKodu) {
        for (YardimCagrisi c : merkezeDusenCagrilar) {
            if (c.getTakipKodu().equals(takipKodu)) {
                c.setSinyalDurumu(DURUM_EKIP_YOLDA);
                logEkle(takipKodu + " (" + c.getVatandasAdi() + ") adresine kurtarma ekibi yönlendirildi.");
                return;
            }
        }
    }

    public synchronized int aktifMeshBaglantiSayisi() {
        int bag = 0;
        for (int i = 0; i < dronelar.size(); i++) {
            for (int j = i + 1; j < dronelar.size(); j++) {
                if (dronelar.get(i).komsuMeshBagliMi(dronelar.get(j))) bag++;
            }
        }
        return bag;
    }

    public synchronized YardimCagrisi vatandasKendiCagrisiniBul(String kod) {
        for (YardimCagrisi c : merkezeDusenCagrilar) {
            if (c.getTakipKodu().equals(kod)) return c;
        }
        for (YardimCagrisi gizli : sahadakiGizliSinyaller) {
            if (gizli.getTakipKodu().equals(kod)) return gizli;
        }
        return null;
    }

    public synchronized YardimCagrisi vatandasSonCagrisiniBul(String adSoyad) {
        if (adSoyad == null || adSoyad.trim().isEmpty()) return null;
        for (YardimCagrisi c : merkezeDusenCagrilar) {
            if (c.getVatandasAdi().equalsIgnoreCase(adSoyad.trim())) return c;
        }
        for (int i = sahadakiGizliSinyaller.size() - 1; i >= 0; i--) {
            YardimCagrisi gizli = sahadakiGizliSinyaller.get(i);
            if (gizli.getVatandasAdi().equalsIgnoreCase(adSoyad.trim())) return gizli;
        }
        return null;
    }

    public synchronized BazDrone droneBul(String id) {
        for (BazDrone d : dronelar) {
            if (d.getId().equals(id)) return d;
        }
        return null;
    }

    public synchronized int aktifDroneSayisi() {
        int s = 0;
        for (BazDrone d : dronelar) {
            if (d.isAktifMi()) s++;
        }
        return s;
    }

    public synchronized int durumaGoreMerkezSayisi(String durum) {
        int s = 0;
        for (YardimCagrisi c : merkezeDusenCagrilar) {
            if (durum.equals(c.getSinyalDurumu())) s++;
        }
        return s;
    }

    private void logEkle(String mesaj) {
        String hamSaat = LocalTime.now().toString();
        String zaman = hamSaat.length() >= 8 ? hamSaat.substring(0, 8) : hamSaat;
        islemGecmisi.add(0, "[" + zaman + "] " + mesaj);
        if (islemGecmisi.size() > 60) {
            islemGecmisi.remove(islemGecmisi.size() - 1);
        }
    }

    public synchronized double getMinEnlem() { return minEnlem; }
    public synchronized double getMaxEnlem() { return maxEnlem; }
    public synchronized double getMinBoylam() { return minBoylam; }
    public synchronized double getMaxBoylam() { return maxBoylam; }
    public synchronized List<BazDrone> getDronelar() { return dronelar; }
    public synchronized List<YardimCagrisi> getMerkezeDusenCagrilar() { return merkezeDusenCagrilar; }
    public synchronized List<String> getIslemGecmisi() { return islemGecmisi; }
}
