package com.buradayim.sunucu;

import com.buradayim.model.BazDrone;
import com.buradayim.model.Vatandas;
import com.buradayim.model.YardimCagrisi;
import com.buradayim.servis.SistemYoneticisi;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Giriş / Kayıt / Misafir akışlarını ve Vatandaş - Yetkili ekranlarını yöneten yerel sunucu.
 */
public class WebSunucu {
    private final SistemYoneticisi sistem;
    private final int port;
    private HttpServer sunucu;
    private Timer hareketZamanlayici;

    public WebSunucu(SistemYoneticisi sistem, int port) {
        this.sistem = sistem;
        this.port = port;
    }

    public void baslat() throws IOException {
        sunucu = HttpServer.create(new InetSocketAddress(port), 0);

        sunucu.createContext("/", ex -> dosyaGonder(ex, "web/index.html", "text/html; charset=UTF-8"));
        sunucu.createContext("/style.css", ex -> dosyaGonder(ex, "web/style.css", "text/css; charset=UTF-8"));
        sunucu.createContext("/app.js", ex -> dosyaGonder(ex, "web/app.js", "application/javascript; charset=UTF-8"));

        // Kimlik Doğrulama (Giriş & Kayıt)
        sunucu.createContext("/api/giris", this::girisIsle);
        sunucu.createContext("/api/kayit", this::kayitIsle);

        // Vatandaş İşlemleri
        sunucu.createContext("/api/genel-durum", this::genelDurumIsle);
        sunucu.createContext("/api/cagri-ekle", this::cagriEkleIsle);

        // Yetkili İşlemleri (admin / 12345 doğrulaması)
        sunucu.createContext("/api/yetkili-durum", this::yetkiliDurumIsle);
        sunucu.createContext("/api/simulasyon", this::simulasyonIsle);
        sunucu.createContext("/api/drone-islem", this::droneIslemIsle);
        sunucu.createContext("/api/ekip-yonlendir", this::ekipYonlendirIsle);

        sunucu.start();

        hareketZamanlayici = new Timer(true);
        hareketZamanlayici.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                sistem.simulasyonAdimiIlerlet();
            }
        }, 800, 800);
    }

    /**
     * Ortak Giriş Kapısı:
     * - admin / 12345 girilirse rol="YETKILI" döner ve Yetkili Komuta Merkezine yönlendirir.
     * - Kayıtlı vatandaş girerse rol="VATANDAS" ve sağlık/kan grubu profilini döner.
     */
    private void girisIsle(HttpExchange ex) throws IOException {
        Map<String, String> p = formCozumle(istekGovdesi(ex));
        String id = p.getOrDefault("kullaniciAdi", "");
        String pw = p.getOrDefault("sifre", "");

        if (sistem.yetkiliKimlikDogruMu(id, pw)) {
            jsonYanit(ex, 200, "{\"ok\":true,\"rol\":\"YETKILI\",\"adSoyad\":\"Komuta Yetkilisi\"}");
            return;
        }

        Vatandas v = sistem.vatandasGirisYap(id, pw);
        if (v != null) {
            YardimCagrisi son = sistem.vatandasSonCagrisiniBul(v.getAdSoyad());
            StringBuilder json = new StringBuilder();
            json.append("{\"ok\":true,\"rol\":\"VATANDAS\",")
                .append("\"adSoyad\":\"").append(temizle(v.getAdSoyad())).append("\",")
                .append("\"yas\":").append(v.getYas()).append(",")
                .append("\"kanGrubu\":\"").append(temizle(v.getKanGrubu())).append("\",")
                .append("\"saglikNotu\":\"").append(temizle(v.getSaglikNotu())).append("\"");
            if (son != null) {
                json.append(",\"sonCagriKod\":\"").append(temizle(son.getTakipKodu())).append("\",")
                    .append("\"sonCagriDurum\":\"").append(temizle(son.getSinyalDurumu())).append("\",")
                    .append("\"sonCagriDrone\":\"").append(temizle(son.getYakalayanDroneAdi())).append("\",")
                    .append("\"sonCagriMesaj\":\"").append(temizle(son.vatandasPozitifMesaji())).append("\"");
            }
            json.append("}");
            jsonYanit(ex, 200, json.toString());
            return;
        }

        jsonYanit(ex, 401, "{\"ok\":false,\"hata\":\"Kullanıcı adı veya şifre hatalı!\"}");
    }

    private void kayitIsle(HttpExchange ex) throws IOException {
        Map<String, String> p = formCozumle(istekGovdesi(ex));
        try {
            Vatandas v = sistem.vatandasKayitOl(
                    p.get("kullaniciAdi"), p.get("sifre"), p.get("adSoyad"),
                    p.get("yas"), p.get("kanGrubu"), p.get("saglikNotu"));
            String json = "{\"ok\":true,\"rol\":\"VATANDAS\","
                    + "\"adSoyad\":\"" + temizle(v.getAdSoyad()) + "\","
                    + "\"yas\":" + v.getYas() + ","
                    + "\"kanGrubu\":\"" + temizle(v.getKanGrubu()) + "\","
                    + "\"saglikNotu\":\"" + temizle(v.getSaglikNotu()) + "\"}";
            jsonYanit(ex, 200, json);
        } catch (IllegalArgumentException hata) {
            jsonYanit(ex, 400, "{\"ok\":false,\"hata\":\"" + temizle(hata.getMessage()) + "\"}");
        }
    }

    private void genelDurumIsle(HttpExchange ex) throws IOException {
        Map<String, String> sorgu = formCozumle(ex.getRequestURI().getRawQuery());
        String takipKodu = sorgu.getOrDefault("kod", "");
        YardimCagrisi kendiCagrisi = takipKodu.isEmpty() ? null : sistem.vatandasKendiCagrisiniBul(takipKodu);

        StringBuilder sb = new StringBuilder("{");
        sb.append("\"simulasyonAktif\":").append(sistem.isSimulasyonAktif()).append(",");
        sb.append("\"aktifDrone\":").append(sistem.aktifDroneSayisi()).append(",");
        sb.append("\"meshBaglanti\":").append(sistem.aktifMeshBaglantiSayisi());

        if (kendiCagrisi != null) {
            sb.append(",\"cagriDurumu\":\"").append(temizle(kendiCagrisi.getSinyalDurumu())).append("\",");
            sb.append("\"yakalayanDrone\":\"").append(temizle(kendiCagrisi.getYakalayanDroneAdi())).append("\",");
            sb.append("\"pozitifMesaj\":\"").append(temizle(kendiCagrisi.vatandasPozitifMesaji())).append("\"");
        }
        sb.append("}");
        jsonYanit(ex, 200, sb.toString());
    }

    private void cagriEkleIsle(HttpExchange ex) throws IOException {
        Map<String, String> p = formCozumle(istekGovdesi(ex));
        try {
            YardimCagrisi yeni = sistem.cagriEkleMetinle(
                    p.get("adSoyad"), p.get("yas"), p.get("kanGrubu"), p.get("saglikNotu"),
                    p.get("enlem"), p.get("boylam"), p.get("acikAdres"),
                    p.get("katNo"), p.get("aciklama"));

            String json = "{\"ok\":true,"
                    + "\"kod\":\"" + temizle(yeni.getTakipKodu()) + "\","
                    + "\"durum\":\"" + temizle(yeni.getSinyalDurumu()) + "\","
                    + "\"yakalayanDrone\":\"" + temizle(yeni.getYakalayanDroneAdi()) + "\","
                    + "\"pozitifMesaj\":\"" + temizle(yeni.vatandasPozitifMesaji()) + "\"}";
            jsonYanit(ex, 200, json);
        } catch (IllegalArgumentException hata) {
            jsonYanit(ex, 400, "{\"ok\":false,\"hata\":\"" + temizle(hata.getMessage()) + "\"}");
        }
    }

    private boolean yetkiliMi(HttpExchange ex) {
        String id = ex.getRequestHeaders().getFirst("X-Yetkili-Id");
        String pw = ex.getRequestHeaders().getFirst("X-Yetkili-Pw");
        return sistem.yetkiliKimlikDogruMu(id, pw);
    }

    private void yetkiliDurumIsle(HttpExchange ex) throws IOException {
        if (!yetkiliMi(ex)) {
            jsonYanit(ex, 401, "{\"ok\":false,\"hata\":\"Yetkisiz erişim.\"}");
            return;
        }

        List<BazDrone> dronelar = sistem.getDronelar();
        List<YardimCagrisi> merkezeDusenler = sistem.getMerkezeDusenCagrilar();

        StringBuilder sb = new StringBuilder("{");
        sb.append("\"simulasyonAktif\":").append(sistem.isSimulasyonAktif()).append(",");
        sb.append("\"aktifDrone\":").append(sistem.aktifDroneSayisi()).append(",");
        sb.append("\"meshBaglanti\":").append(sistem.aktifMeshBaglantiSayisi()).append(",");
        sb.append("\"gorulenSayi\":").append(sistem.durumaGoreMerkezSayisi(SistemYoneticisi.DURUM_GORULDU)).append(",");
        sb.append("\"yonlendirilenSayi\":").append(sistem.durumaGoreMerkezSayisi(SistemYoneticisi.DURUM_EKIP_YOLDA)).append(",");
        sb.append("\"kapsamaDerece\":").append(String.format(Locale.US, "%.4f", BazDrone.KAPSAMA_DERECE)).append(",");
        sb.append("\"minEnlem\":").append(String.format(Locale.US, "%.4f", sistem.getMinEnlem())).append(",");
        sb.append("\"maxEnlem\":").append(String.format(Locale.US, "%.4f", sistem.getMaxEnlem())).append(",");
        sb.append("\"minBoylam\":").append(String.format(Locale.US, "%.4f", sistem.getMinBoylam())).append(",");
        sb.append("\"maxBoylam\":").append(String.format(Locale.US, "%.4f", sistem.getMaxBoylam())).append(",");

        sb.append("\"dronelar\":[");
        for (int i = 0; i < dronelar.size(); i++) {
            BazDrone d = dronelar.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"id\":\"").append(temizle(d.getId())).append("\",")
              .append("\"ad\":\"").append(temizle(d.getAd())).append("\",")
              .append("\"enlem\":").append(String.format(Locale.US, "%.6f", d.getEnlem())).append(",")
              .append("\"boylam\":").append(String.format(Locale.US, "%.6f", d.getBoylam())).append(",")
              .append("\"koordinat\":\"").append(temizle(d.koordinatMetni())).append("\",")
              .append("\"pil\":").append(d.getPilYuzdesi()).append(",")
              .append("\"aktif\":").append(d.isAktifMi()).append(",")
              .append("\"kritik\":").append(d.kritikPilMi()).append("}");
        }
        sb.append("],");

        sb.append("\"meshHatlar\":[");
        boolean ilkHat = true;
        for (int i = 0; i < dronelar.size(); i++) {
            for (int j = i + 1; j < dronelar.size(); j++) {
                if (dronelar.get(i).komsuMeshBagliMi(dronelar.get(j))) {
                    if (!ilkHat) sb.append(",");
                    sb.append("[").append(i).append(",").append(j).append("]");
                    ilkHat = false;
                }
            }
        }
        sb.append("],");

        sb.append("\"cagrilar\":[");
        for (int i = 0; i < merkezeDusenler.size(); i++) {
            YardimCagrisi c = merkezeDusenler.get(i);
            if (i > 0) sb.append(",");
            sb.append("{\"kod\":\"").append(temizle(c.getTakipKodu())).append("\",")
              .append("\"ad\":\"").append(temizle(c.getVatandasAdi())).append("\",")
              .append("\"yas\":").append(c.getYas()).append(",")
              .append("\"kanGrubu\":\"").append(temizle(c.getKanGrubu())).append("\",")
              .append("\"saglikNotu\":\"").append(temizle(c.getSaglikNotu())).append("\",")
              .append("\"enlem\":").append(String.format(Locale.US, "%.6f", c.getEnlem())).append(",")
              .append("\"boylam\":").append(String.format(Locale.US, "%.6f", c.getBoylam())).append(",")
              .append("\"koordinat\":\"").append(temizle(c.koordinatMetni())).append("\",")
              .append("\"acikAdres\":\"").append(temizle(c.getAcikAdres())).append("\",")
              .append("\"kat\":\"").append(temizle(c.katMetni())).append("\",")
              .append("\"durum\":\"").append(temizle(c.getSinyalDurumu())).append("\",")
              .append("\"drone\":\"").append(temizle(c.getYakalayanDroneAdi())).append("\",")
              .append("\"aciklama\":\"").append(temizle(c.getAciklama())).append("\",")
              .append("\"saat\":\"").append(temizle(c.getSaat())).append("\"}");
        }
        sb.append("],");

        sb.append("\"loglar\":[");
        List<String> loglar = sistem.getIslemGecmisi();
        for (int i = 0; i < loglar.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("\"").append(temizle(loglar.get(i))).append("\"");
        }
        sb.append("]}");

        jsonYanit(ex, 200, sb.toString());
    }

    private void simulasyonIsle(HttpExchange ex) throws IOException {
        if (!yetkiliMi(ex)) {
            jsonYanit(ex, 401, "{\"ok\":false,\"hata\":\"Bu işlem yalnızca yetkili personel içindir.\"}");
            return;
        }
        Map<String, String> p = formCozumle(istekGovdesi(ex));
        String islem = p.getOrDefault("islem", "");
        if ("baslat".equals(islem)) {
            sistem.simulasyonuBaslat();
            jsonYanit(ex, 200, "{\"ok\":true,\"simulasyonAktif\":true,\"mesaj\":\"Mw 5.0+ Deprem Simülasyonu başlatıldı: 16 Baz-Drone İstanbul üzerinde taramaya çıktı!\"}");
        } else {
            sistem.simulasyonuDurdur();
            jsonYanit(ex, 200, "{\"ok\":true,\"simulasyonAktif\":false,\"mesaj\":\"Filo istasyona döndürüldü ve bekleme moduna alındı.\"}");
        }
    }

    private void droneIslemIsle(HttpExchange ex) throws IOException {
        if (!yetkiliMi(ex)) {
            jsonYanit(ex, 401, "{\"ok\":false,\"hata\":\"Yetkisiz işlem.\"}");
            return;
        }
        Map<String, String> p = formCozumle(istekGovdesi(ex));
        String islem = p.getOrDefault("islem", "");
        String id = p.getOrDefault("droneId", "");
        try {
            String mesaj;
            switch (islem) {
                case "pil":
                    mesaj = sistem.dronePilTuketimiSimuleEt(id, 25);
                    break;
                case "sarj":
                    sistem.droneSarjEt(id);
                    mesaj = "Drone %100 şarj edildi ve yedek olarak hazır.";
                    break;
                default:
                    throw new IllegalArgumentException("Geçersiz drone komutu.");
            }
            jsonYanit(ex, 200, "{\"ok\":true,\"mesaj\":\"" + temizle(mesaj) + "\"}");
        } catch (IllegalArgumentException hata) {
            jsonYanit(ex, 400, "{\"ok\":false,\"hata\":\"" + temizle(hata.getMessage()) + "\"}");
        }
    }

    private void ekipYonlendirIsle(HttpExchange ex) throws IOException {
        if (!yetkiliMi(ex)) {
            jsonYanit(ex, 401, "{\"ok\":false,\"hata\":\"Yetkisiz işlem.\"}");
            return;
        }
        Map<String, String> p = formCozumle(istekGovdesi(ex));
        sistem.ekipYonlendirildiIsaretle(p.getOrDefault("kod", ""));
        jsonYanit(ex, 200, "{\"ok\":true,\"mesaj\":\"Saha kurtarma ekibi adrese yönlendirildi.\"}");
    }

    private static Map<String, String> formCozumle(String govde) {
        Map<String, String> map = new HashMap<>();
        if (govde == null || govde.isEmpty()) return map;
        for (String parca : govde.split("&")) {
            String[] kv = parca.split("=", 2);
            String k = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String v = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            map.put(k, v);
        }
        return map;
    }

    private static String istekGovdesi(HttpExchange ex) throws IOException {
        return new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void dosyaGonder(HttpExchange ex, String yol, String mime) throws IOException {
        byte[] icerik = Files.readAllBytes(Path.of(yol));
        ex.getResponseHeaders().set("Content-Type", mime);
        ex.sendResponseHeaders(200, icerik.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(icerik);
        }
    }

    private static void jsonYanit(HttpExchange ex, int kod, String json) throws IOException {
        byte[] b = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(kod, b.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(b);
        }
    }

    private static String temizle(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
