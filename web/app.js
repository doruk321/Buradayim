// Oturum & Rol Durumu ('YOK' | 'VATANDAS' | 'MISAFIR' | 'YETKILI')
let aktifRol = 'YOK';
let aktifGorunum = 'auth';

// Yetkili Komuta Kimlik Bilgileri (admin / 12345 doğrulandığında saklanır)
let yetkiliId = '';
let yetkiliPw = '';
let yetkiliVeri = null;
let aktifFiltre = 'TUMU';

// Vatandaş Çağrı Takip Durumu
let sonGonderilenKod = '';

// Canlı İstanbul & Türkiye Deprem Verileri
let canliDepremler = [];
let aktifDepremKaynagi = 'KANDİLLİ RASATHANESİ';
let depremFiltreModu = 'MARMARA';
let seciliDepremIndeks = -1;

function esc(metin) {
  if (metin === null || metin === undefined) return '';
  return String(metin)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}

function saatGuncelle() {
  const el = document.getElementById('nav-clock');
  if (el) el.textContent = new Date().toLocaleTimeString('tr-TR', { hour12: false });
}
setInterval(saatGuncelle, 1000);
saatGuncelle();

function toastGoster(mesaj, hataMi = false) {
  const kutu = document.getElementById('toast-stack');
  const el = document.createElement('div');
  el.className = 'toast-item' + (hataMi ? ' err' : '');
  el.textContent = mesaj;
  kutu.appendChild(el);
  setTimeout(() => el.remove(), 3800);
}

async function formPost(adres, nesne, ekBasliklar = {}) {
  const govde = Object.entries(nesne)
    .map(([k, v]) => encodeURIComponent(k) + '=' + encodeURIComponent(v ?? ''))
    .join('&');
  const yanit = await fetch(adres, {
    method: 'POST',
    headers: Object.assign({ 'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8' }, ekBasliklar),
    body: govde
  });
  const veri = await yanit.json();
  if (!yanit.ok || veri.ok === false) {
    throw new Error(veri.hata || 'İşlem tamamlanamadı.');
  }
  return veri;
}

// 1) GİRİŞ / KAYIT / MİSAFİR YÖNETİMİ
function authSekmeSec(mod) {
  const girisMi = mod === 'giris';
  document.getElementById('auth-tab-login').classList.toggle('active', girisMi);
  document.getElementById('auth-tab-register').classList.toggle('active', !girisMi);
  document.getElementById('form-login').classList.toggle('hidden', !girisMi);
  document.getElementById('form-register').classList.toggle('hidden', girisMi);
  document.getElementById('login-err').classList.add('hidden');
  document.getElementById('reg-err').classList.add('hidden');
}

async function sistemeGirisYap(ev) {
  ev.preventDefault();
  const errEl = document.getElementById('login-err');
  errEl.classList.add('hidden');

  const kullaniciAdi = document.getElementById('login-id').value.trim();
  const sifre = document.getElementById('login-pw').value.trim();

  try {
    const r = await formPost('/api/giris', { kullaniciAdi, sifre });
    if (r.rol === 'YETKILI') {
      yetkiliId = kullaniciAdi;
      yetkiliPw = sifre;
      oturumuBaslat('YETKILI', { adSoyad: 'Yetkili Komuta' });
      toastGoster('Yetkili Komuta Merkezine hoş geldiniz.');
    } else {
      oturumuBaslat('VATANDAS', {
        adSoyad: r.adSoyad,
        yas: r.yas,
        kanGrubu: r.kanGrubu,
        saglikNotu: r.saglikNotu
      });
      if (r.sonCagriKod) {
        sonGonderilenKod = r.sonCagriKod;
        pozitifKartiGuncelle(r.sonCagriKod, r.sonCagriDurum, r.sonCagriDrone || '-', r.sonCagriMesaj);
      }
      toastGoster('Hoş geldiniz, ' + r.adSoyad + '. Sağlık bilgileriniz hazırlandı.');
    }
  } catch (e) {
    errEl.textContent = e.message;
    errEl.classList.remove('hidden');
  }
}

async function vatandasKayitOl(ev) {
  ev.preventDefault();
  const errEl = document.getElementById('reg-err');
  errEl.classList.add('hidden');

  try {
    const r = await formPost('/api/kayit', {
      kullaniciAdi: document.getElementById('reg-id').value.trim(),
      sifre: document.getElementById('reg-pw').value.trim(),
      adSoyad: document.getElementById('reg-name').value.trim(),
      yas: document.getElementById('reg-age').value.trim(),
      kanGrubu: document.getElementById('reg-blood').value,
      saglikNotu: document.getElementById('reg-health').value.trim()
    });

    oturumuBaslat('VATANDAS', {
      adSoyad: r.adSoyad,
      yas: r.yas,
      kanGrubu: r.kanGrubu,
      saglikNotu: r.saglikNotu
    });
    toastGoster('Acil durum profiliniz kaydedildi ve oturumunuz açıldı.');
  } catch (e) {
    errEl.textContent = e.message;
    errEl.classList.remove('hidden');
  }
}

function misafirOlarakGir() {
  oturumuBaslat('MISAFIR', null);
  toastGoster('Misafir acil bildirim ekranı açıldı. Konumunuz otomatik alınıyor.');
}

function oturumuBaslat(rol, profil) {
  aktifRol = rol;

  document.getElementById('auth-screen').classList.add('hidden');
  document.getElementById('app-nav').classList.remove('hidden');
  document.getElementById('session-pill').classList.remove('hidden');
  document.getElementById('btn-logout').classList.remove('hidden');

  const tabVatandas = document.getElementById('tab-vatandas');
  const tabYetkili = document.getElementById('tab-yetkili');
  const pillText = document.getElementById('session-pill-text');

  if (rol === 'YETKILI') {
    // Sadece Yetkili Komuta ve İstanbul Depremler görünür
    tabVatandas.classList.add('hidden');
    tabYetkili.classList.remove('hidden');
    pillText.textContent = 'YETKİLİ: ADMIN';
    gorunumSec('yetkili');
    yetkiliDurumYukle();
  } else {
    // Vatandaş veya Misafir: Sadece Acil Konum Bildir ve İstanbul Depremler görünür
    tabYetkili.classList.add('hidden');
    tabVatandas.classList.remove('hidden');

    const rozet = document.getElementById('citizen-mode-badge');
    const profilKart = document.getElementById('saved-profile-banner');

    if (rol === 'VATANDAS' && profil) {
      pillText.textContent = profil.adSoyad;
      rozet.className = 'plain-sublabel';
      rozet.textContent = 'Kayıtlı Hesap';

      profilKart.classList.remove('hidden');
      document.getElementById('ps-blood').textContent = profil.kanGrubu || 'Bilinmiyor';
      document.getElementById('ps-name-age').textContent = `${profil.adSoyad} · ${profil.yas} Yaş`;
      document.getElementById('ps-health').textContent = 'Sağlık Notu: ' + (profil.saglikNotu || 'Belirtilmedi');

      // Form alanlarını kayıtlı sağlık profiliyle otomatik doldur
      document.getElementById('inp-ad').value = profil.adSoyad || '';
      document.getElementById('inp-yas').value = profil.yas || '';
      document.getElementById('inp-kan').value = profil.kanGrubu || 'Bilinmiyor';
      document.getElementById('inp-saglik').value =
        (profil.saglikNotu && profil.saglikNotu !== 'Belirtilmedi') ? profil.saglikNotu : '';
    } else {
      pillText.textContent = 'Misafir';
      rozet.className = 'plain-sublabel warn';
      rozet.textContent = 'Misafir Modu';
      profilKart.classList.add('hidden');

      document.getElementById('inp-ad').value = '';
      document.getElementById('inp-yas').value = '';
      document.getElementById('inp-kan').value = 'Bilinmiyor';
      document.getElementById('inp-saglik').value = '';
    }

    gorunumSec('vatandas');
    gpsKonumuCek(false);
  }
}

function oturumuKapat() {
  aktifRol = 'YOK';
  aktifGorunum = 'auth';
  yetkiliId = '';
  yetkiliPw = '';
  sonGonderilenKod = '';

  document.getElementById('auth-screen').classList.remove('hidden');
  document.getElementById('view-vatandas').classList.add('hidden');
  document.getElementById('view-depremler').classList.add('hidden');
  document.getElementById('view-yetkili').classList.add('hidden');

  document.getElementById('app-nav').classList.add('hidden');
  document.getElementById('session-pill').classList.add('hidden');
  document.getElementById('btn-logout').classList.add('hidden');
  document.getElementById('citizen-positive-card').classList.add('hidden');
  document.getElementById('login-id').value = '';
  document.getElementById('login-pw').value = '';
}

function anaEkranaDon() {
  if (aktifRol === 'YOK') return;
  if (aktifRol === 'YETKILI') gorunumSec('yetkili');
  else gorunumSec('vatandas');
}

function gorunumSec(hedef) {
  if (aktifRol === 'YOK') return;
  if (hedef === 'yetkili' && aktifRol !== 'YETKILI') return;
  if (hedef === 'vatandas' && aktifRol === 'YETKILI') return;

  aktifGorunum = hedef;
  ['vatandas', 'depremler', 'yetkili'].forEach(v => {
    const viewEl = document.getElementById('view-' + v);
    const tabEl = document.getElementById('tab-' + v);
    if (viewEl) viewEl.classList.toggle('hidden', v !== hedef);
    if (tabEl) tabEl.classList.toggle('active', v === hedef);
  });

  if (hedef === 'depremler') {
    depremEkraniniCiz();
  } else if (hedef === 'yetkili') {
    yetkiliDurumYukle();
  }
}

// 2) GPS KOORDİNATI + AÇIK ADRES ÇÖZÜMLEME
async function acikAdresCozumle(lat, lon) {
  const adresInp = document.getElementById('inp-adres');
  if (!adresInp) return;
  adresInp.value = 'Açık adres çözümleniyor...';
  try {
    const url = `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${encodeURIComponent(lat)}&lon=${encodeURIComponent(lon)}&accept-language=tr`;
    const r = await fetch(url, { headers: { 'Accept': 'application/json' } });
    if (!r.ok) throw new Error('Adres servisi yanıt vermedi');
    const j = await r.json();
    const a = j.address || {};
    const parcalar = [
      a.neighbourhood || a.suburb || a.quarter || a.village,
      a.road ? (a.road + (a.house_number ? ' No:' + a.house_number : '')) : '',
      a.town || a.city_district || a.county,
      a.province || a.state || a.city
    ].filter(Boolean);
    adresInp.value = parcalar.length ? parcalar.join(', ') : (j.display_name || `${lat.toFixed(5)}, ${lon.toFixed(5)}`);
  } catch (e) {
    adresInp.value = `İstanbul Koordinatı (${lat.toFixed(4)}, ${lon.toFixed(4)})`;
  }
}

function gpsKonumuCek(bildirimGoster = false) {
  const rozet = document.getElementById('gps-durum-rozet');
  const rozetMetin = document.getElementById('gps-durum-metin');
  if (!rozet || !rozetMetin) return;

  if (!navigator.geolocation) {
    varsayilanSehirKonumuAta();
    return;
  }

  rozet.className = 'plain-gps fetching';
  rozetMetin.textContent = 'GPS Okunuyor...';

  navigator.geolocation.getCurrentPosition(
    pos => {
      const lat = pos.coords.latitude;
      const lon = pos.coords.longitude;
      document.getElementById('inp-enlem').value = lat.toFixed(5);
      document.getElementById('inp-boylam').value = lon.toFixed(5);
      acikAdresCozumle(lat, lon);

      rozet.className = 'plain-gps ok';
      rozetMetin.textContent = 'Canlı GPS Aktif';
      if (bildirimGoster) toastGoster('Canlı GPS konumu ve açık sokak adresi güncellendi.');
    },
    () => {
      varsayilanSehirKonumuAta();
      if (bildirimGoster) toastGoster('Tarayıcı konum izni kapalı; İstanbul referans GPS atandı.');
    },
    { enableHighAccuracy: true, timeout: 7000, maximumAge: 0 }
  );
}

function varsayilanSehirKonumuAta() {
  const lat = 41.0120;
  const lon = 29.0540;
  document.getElementById('inp-enlem').value = lat.toFixed(5);
  document.getElementById('inp-boylam').value = lon.toFixed(5);
  acikAdresCozumle(lat, lon);
  const rozet = document.getElementById('gps-durum-rozet');
  const rozetMetin = document.getElementById('gps-durum-metin');
  if (rozet && rozetMetin) {
    rozet.className = 'plain-gps ok';
    rozetMetin.textContent = 'İstanbul GPS Hazır';
  }
}

function katSec(deger, btn) {
  document.getElementById('inp-kat').value = String(deger);
  document.querySelectorAll('.seg-btn').forEach(b => b.classList.remove('active'));
  if (btn) btn.classList.add('active');
}

// 3) VATANDAŞ / MİSAFİR ÇAĞRI GÖNDERİMİ
async function cagriGonder(ev) {
  ev.preventDefault();
  const errEl = document.getElementById('form-error');
  errEl.classList.add('hidden');

  try {
    const r = await formPost('/api/cagri-ekle', {
      adSoyad: document.getElementById('inp-ad').value,
      yas: document.getElementById('inp-yas').value,
      kanGrubu: document.getElementById('inp-kan').value,
      saglikNotu: document.getElementById('inp-saglik').value,
      enlem: document.getElementById('inp-enlem').value,
      boylam: document.getElementById('inp-boylam').value,
      acikAdres: document.getElementById('inp-adres').value,
      katNo: document.getElementById('inp-kat').value,
      aciklama: document.getElementById('inp-not').value
    });

    sonGonderilenKod = r.kod;
    document.getElementById('inp-not').value = '';
    if (aktifRol === 'MISAFIR') {
      document.getElementById('inp-ad').value = '';
    }

    pozitifKartiGuncelle(r.kod, r.durum, r.yakalayanDrone || '-', r.pozitifMesaj);
    toastGoster(r.durum === 'Sinyal Aranıyor'
      ? 'Cihazınız acil sinyal yayıyor; en yakın Baz-Drone yaklaştığında merkeze iletilecek.'
      : 'GPS sinyaliniz yakalandı ve kurtarma merkezine ulaştı!');
  } catch (e) {
    errEl.textContent = e.message;
    errEl.classList.remove('hidden');
  }
}

function pozitifKartiGuncelle(kod, durum, droneAdi, mesaj) {
  const kart = document.getElementById('citizen-positive-card');
  const rozet = document.getElementById('pr-badge');
  const baslik = document.getElementById('pr-status-title');
  const govde = document.getElementById('pr-message');
  const alt = document.getElementById('pr-drone-note');

  kart.classList.remove('hidden');
  document.getElementById('pr-code').textContent = 'KAYIT: ' + kod;
  govde.textContent = mesaj;

  const araniyor = durum === 'Sinyal Aranıyor';
  const ekipYolda = durum === 'Ekip Yönlendirildi';
  kart.classList.toggle('searching', araniyor);
  rozet.className = 'tag-chip ' + (araniyor ? 'amber' : 'green');
  if (ekipYolda) {
    baslik.textContent = 'KURTARMA EKİBİ YOLDA';
    alt.textContent = 'Kurtarma ekibi adresinize yönlendirildi.';
  } else if (!araniyor) {
    baslik.textContent = 'GPS SİNYALİNİZ GÖRÜLDÜ';
    alt.textContent = 'Konumunuz yetkili kurtarma merkezine ulaştı.';
  } else {
    baslik.textContent = 'YEREL SİNYAL YAYINDA (DRONE YAKLAŞIYOR)';
    alt.textContent = 'Bölgenize yaklaşan hareketli Baz-Drone sinyalinizi aldığı saniye bu ekran otomatik güncellenecektir.';
  }
}

// 4) CANLI İSTANBUL & MARMARA DEPREMLER EKRANI
function marmaraBolgesiMi(q) {
  const cografik = q.enlem >= 39.85 && q.enlem <= 41.45 && q.boylam >= 26.75 && q.boylam <= 30.45;
  const ust = (q.yer || '').toUpperCase();
  const anahtar = ['ISTANBUL', 'İSTANBUL', 'MARMARA', 'YALOVA', 'TEKIRDAG', 'TEKİRDAĞ', 'KOCAELI', 'KOCAELİ', 'BURSA', 'ADALAR', 'SILIVRI', 'SİLİVRİ'];
  return cografik || anahtar.some(k => ust.includes(k));
}

async function istanbulDepremleriCek(manuelBildirim = false) {
  const kaynakRozet = document.getElementById('quake-source-pill');
  if (kaynakRozet) kaynakRozet.textContent = 'GÜNCELLENİYOR...';

  // 1) Kandilli Rasathanesi Canlı API
  try {
    const r1 = await fetch('https://api.orhanaydogdu.com.tr/deprem/kandilli/live?limit=150');
    if (r1.ok) {
      const j1 = await r1.json();
      if (j1 && Array.isArray(j1.result) && j1.result.length > 0) {
        canliDepremler = j1.result.map(x => ({
          yer: x.title || 'Türkiye',
          mw: Number(x.mag || 0),
          derinlik: Number(x.depth || 0),
          tarihSaat: x.date_time || '',
          enlem: x.geojson && x.geojson.coordinates ? Number(x.geojson.coordinates[1]) : Number(x.lat || 41.0),
          boylam: x.geojson && x.geojson.coordinates ? Number(x.geojson.coordinates[0]) : Number(x.lon || 29.0)
        }));
        aktifDepremKaynagi = 'KANDİLLİ RASATHANESİ (CANLI)';
        depremVerisiHazir(manuelBildirim);
        return;
      }
    }
  } catch (ignored) {}

  // 2) AFAD Canlı API Yedeği
  try {
    const r2 = await fetch('https://api.orhanaydogdu.com.tr/deprem/afad/live?limit=150');
    if (r2.ok) {
      const j2 = await r2.json();
      if (j2 && Array.isArray(j2.result) && j2.result.length > 0) {
        canliDepremler = j2.result.map(x => ({
          yer: x.title || 'Türkiye',
          mw: Number(x.mag || 0),
          derinlik: Number(x.depth || 0),
          tarihSaat: x.date_time || '',
          enlem: x.geojson && x.geojson.coordinates ? Number(x.geojson.coordinates[1]) : Number(x.lat || 41.0),
          boylam: x.geojson && x.geojson.coordinates ? Number(x.geojson.coordinates[0]) : Number(x.lon || 29.0)
        }));
        aktifDepremKaynagi = 'AFAD SİSMİK AĞI (CANLI)';
        depremVerisiHazir(manuelBildirim);
        return;
      }
    }
  } catch (ignored) {}

  // 3) EMSC Resmi Sismoloji API Yedeği
  try {
    const r3 = await fetch('https://www.seismicportal.eu/fdsnws/event/1/query?format=json&limit=100&minlat=35.8&maxlat=42.2&minlon=25.8&maxlon=45.0');
    if (r3.ok) {
      const j3 = await r3.json();
      if (j3 && Array.isArray(j3.features) && j3.features.length > 0) {
        canliDepremler = j3.features.map(f => ({
          yer: f.properties.flynn_region || 'Türkiye / Doğu Akdeniz',
          mw: Number(f.properties.mag || 0),
          derinlik: Number(f.properties.depth || 0),
          tarihSaat: new Date(f.properties.time).toLocaleString('tr-TR', { hour12: false }),
          enlem: Number(f.geometry.coordinates[1]),
          boylam: Number(f.geometry.coordinates[0])
        }));
        aktifDepremKaynagi = 'EMSC SİSMOLOJİ MERKEZİ (CANLI)';
        depremVerisiHazir(manuelBildirim);
        return;
      }
    }
  } catch (ignored) {}

  // 4) USGS Sismik Ağı Yedeği
  try {
    const r4 = await fetch('https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson&minlatitude=35.8&maxlatitude=42.2&minlongitude=25.8&maxlongitude=45.0&limit=60');
    if (r4.ok) {
      const j4 = await r4.json();
      if (j4 && Array.isArray(j4.features)) {
        canliDepremler = j4.features.map(f => ({
          yer: f.properties.place || 'Marmara / Türkiye',
          mw: Number(f.properties.mag || 0),
          derinlik: Number(f.geometry.coordinates[2] || 0),
          tarihSaat: new Date(f.properties.time).toLocaleString('tr-TR', { hour12: false }),
          enlem: Number(f.geometry.coordinates[1]),
          boylam: Number(f.geometry.coordinates[0])
        }));
        aktifDepremKaynagi = 'USGS KÜRESEL SİSMİK AĞ';
        depremVerisiHazir(manuelBildirim);
        return;
      }
    }
  } catch (ignored) {}

  if (kaynakRozet) kaynakRozet.textContent = 'ÇEVRİMDIŞI MOD';
}

function depremVerisiHazir(manuelBildirim) {
  const simdi = new Date().toLocaleTimeString('tr-TR', { hour12: false });
  const kaynakRozet = document.getElementById('quake-source-pill');
  const sonSync = document.getElementById('quake-last-sync');
  if (kaynakRozet) kaynakRozet.textContent = aktifDepremKaynagi;
  if (sonSync) sonSync.textContent = 'Son güncelleme: ' + simdi;

  depremEkraniniCiz();

  if (manuelBildirim) {
    toastGoster('Güncel deprem verileri yenilendi (' + canliDepremler.length + ' kayıt).');
  }
}

function depremBolgeFiltre(mod, btn) {
  depremFiltreModu = mod;
  seciliDepremIndeks = -1;
  document.querySelectorAll('#view-depremler .f-seg').forEach(b => b.classList.remove('active'));
  if (btn) btn.classList.add('active');
  depremEkraniniCiz();
}

function depremSatirSec(idx) {
  seciliDepremIndeks = idx;
  depremEkraniniCiz();
}

function depremEkraniniCiz() {
  const listeEl = document.getElementById('istanbul-deprem-listesi');
  if (!listeEl) return;

  const marmaraKayitlari = canliDepremler.filter(marmaraBolgesiMi);
  let filtreli = canliDepremler;
  let otomatikGenisletildi = false;

  if (depremFiltreModu === 'MARMARA') {
    if (marmaraKayitlari.length > 0) {
      filtreli = marmaraKayitlari;
    } else {
      filtreli = canliDepremler;
      otomatikGenisletildi = true;
    }
  } else if (depremFiltreModu === 'BUYUK') {
    filtreli = canliDepremler.filter(q => q.mw >= 3.0);
  }

  document.getElementById('q-stat-count').textContent = filtreli.length;
  if (filtreli.length > 0) {
    const enBuyuk = [...filtreli].sort((a, b) => b.mw - a.mw)[0];
    const ortDerinlik = filtreli.reduce((t, x) => t + x.derinlik, 0) / filtreli.length;
    document.getElementById('q-stat-max').textContent = 'Mw ' + enBuyuk.mw.toFixed(1);
    document.getElementById('q-stat-max-place').textContent = enBuyuk.yer.slice(0, 28);
    document.getElementById('q-stat-depth').textContent = ortDerinlik.toFixed(1) + ' km';
  } else {
    document.getElementById('q-stat-max').textContent = '--';
    document.getElementById('q-stat-depth').textContent = '--';
  }

  const gosterilenDilim = filtreli.slice(0, 60);
  const seciliDeprem = seciliDepremIndeks >= 0 ? gosterilenDilim[seciliDepremIndeks] : null;
  marmaraSismikHaritasiniCiz(marmaraKayitlari, seciliDeprem);

  if (!gosterilenDilim.length) {
    listeEl.innerHTML = `<div style="padding:36px;text-align:center;color:var(--fg-2)">Bu filtreye uygun güncel sarsıntı kaydı bulunamadı.</div>`;
    return;
  }

  const bilgiNotu = otomatikGenisletildi
    ? `<div style="padding:10px 16px;background:rgba(59,130,246,0.08);border-bottom:1px solid var(--line);font-size:12px;color:#93C5FD">Son kayıtlarda Marmara içi sarsıntı bulunmadığı için Türkiye geneli güncel depremler listeleniyor.</div>`
    : '';

  listeEl.innerHTML = bilgiNotu + gosterilenDilim.map((q, idx) => {
    const sinif = q.mw >= 5.0 ? 'high' : (q.mw >= 3.0 ? 'mid' : 'low');
    const etiket = q.mw >= 5.0 ? 'ACİL EŞİK' : (q.mw >= 3.0 ? 'HİSSEDİLİR' : 'DÜŞÜK');
    const etiketStil = q.mw >= 5.0 ? 'red-soft' : (q.mw >= 3.0 ? 'amber' : 'neutral');
    return `
      <div class="quake-item ${seciliDepremIndeks === idx ? 'selected-quake' : ''}" style="cursor:pointer" onclick="depremSatirSec(${idx})">
        <div class="mag-badge ${sinif}">${q.mw.toFixed(1)}</div>
        <div>
          <div class="qi-title">${esc(q.yer)}</div>
          <div class="qi-meta">
            <span>DERİNLİK: ${q.derinlik.toFixed(1)} km</span>
            <span>KOORD: ${q.enlem.toFixed(3)}N, ${q.boylam.toFixed(3)}E</span>
            <span>TARİH: ${esc(q.tarihSaat)}</span>
          </div>
        </div>
        <div>
          <span class="tag-chip ${etiketStil}">${etiket}</span>
        </div>
      </div>
    `;
  }).join('');
}

function marmaraSismikHaritasiniCiz(marmaraDepremleri, odaktakiDeprem) {
  const canvas = document.getElementById('marmara-quake-canvas');
  if (!canvas) return;
  const ctx = canvas.getContext('2d');
  const W = canvas.width;
  const H = canvas.height;

  ctx.clearRect(0, 0, W, H);
  ctx.fillStyle = '#111519';
  ctx.fillRect(0, 0, W, H);

  const minLon = 26.80, maxLon = 30.40;
  const minLat = 39.90, maxLat = 41.40;
  const xC = lon => 36 + ((lon - minLon) / (maxLon - minLon)) * (W - 56);
  const yC = lat => H - 28 - ((lat - minLat) / (maxLat - minLat)) * (H - 46);

  ctx.strokeStyle = 'rgba(255, 255, 255, 0.05)';
  ctx.lineWidth = 1;
  ctx.font = '10px "IBM Plex Mono", monospace';
  ctx.fillStyle = '#6E7580';

  [27.0, 28.0, 29.0, 30.0].forEach(lon => {
    const x = xC(lon);
    ctx.beginPath(); ctx.moveTo(x, 12); ctx.lineTo(x, H - 22); ctx.stroke();
    ctx.fillText(lon.toFixed(1) + 'E', x - 14, H - 8);
  });
  [40.2, 40.6, 41.0].forEach(lat => {
    const y = yC(lat);
    ctx.beginPath(); ctx.moveTo(36, y); ctx.lineTo(W - 14, y); ctx.stroke();
    ctx.fillText(lat.toFixed(1) + 'N', 4, y + 3);
  });

  const karaCiz = noktalar => {
    ctx.beginPath();
    noktalar.forEach(([lon, lat], idx) => {
      if (idx === 0) ctx.moveTo(xC(lon), yC(lat));
      else ctx.lineTo(xC(lon), yC(lat));
    });
    ctx.closePath();
    ctx.fillStyle = '#1C2026';
    ctx.fill();
    ctx.strokeStyle = '#383E47';
    ctx.lineWidth = 1.1;
    ctx.stroke();
  };

  karaCiz([
    [26.82, 41.38], [29.02, 41.26], [29.05, 41.03], [28.97, 41.00],
    [28.78, 40.97], [28.20, 41.06], [27.52, 40.97], [26.82, 40.60]
  ]);
  karaCiz([
    [29.09, 41.24], [30.38, 41.18], [30.38, 40.74], [29.92, 40.76],
    [29.35, 40.82], [29.03, 40.98], [29.07, 41.08]
  ]);
  karaCiz([
    [26.82, 40.42], [27.85, 40.48], [28.88, 40.38], [29.52, 40.66],
    [28.95, 40.65], [29.95, 40.68], [30.38, 40.62], [30.38, 39.92], [26.82, 39.92]
  ]);

  const fayNoktalari = [
    [27.05, 40.68], [27.65, 40.82], [28.25, 40.88],
    [28.88, 40.84], [29.18, 40.79], [29.92, 40.73], [30.35, 40.71]
  ];
  ctx.save();
  ctx.strokeStyle = 'rgba(232, 93, 42, 0.78)';
  ctx.lineWidth = 1.8;
  ctx.setLineDash([6, 4]);
  ctx.beginPath();
  fayNoktalari.forEach(([lon, lat], i) => {
    if (i === 0) ctx.moveTo(xC(lon), yC(lat));
    else ctx.lineTo(xC(lon), yC(lat));
  });
  ctx.stroke();
  ctx.restore();

  const merkezler = [
    { ad: 'Silivri', lon: 28.24, lat: 41.07, ox: 5, oy: -4 },
    { ad: 'Avcılar', lon: 28.72, lat: 40.98, ox: -40, oy: -5 },
    { ad: 'Kadıköy', lon: 29.03, lat: 40.99, ox: 5, oy: 12 },
    { ad: 'Sancaktepe', lon: 29.23, lat: 41.01, ox: 6, oy: -6 },
    { ad: 'Adalar', lon: 29.12, lat: 40.87, ox: 6, oy: 4 },
    { ad: 'Yalova', lon: 29.27, lat: 40.65, ox: 6, oy: 4 },
    { ad: 'Tekirdağ', lon: 27.51, lat: 40.98, ox: 5, oy: -4 }
  ];
  ctx.font = '500 10px "Plus Jakarta Sans", sans-serif';
  merkezler.forEach(m => {
    const x = xC(m.lon), y = yC(m.lat);
    ctx.fillStyle = '#6E7580';
    ctx.fillRect(x - 1.5, y - 1.5, 3, 3);
    ctx.fillStyle = '#A1A7B0';
    ctx.fillText(m.ad, x + m.ox, y + m.oy);
  });

  marmaraDepremleri.forEach(q => {
    const x = xC(q.boylam);
    const y = yC(q.enlem);
    const renk = q.mw >= 5.0 ? '#E85D2A' : (q.mw >= 3.0 ? '#D49B35' : '#49A078');
    const r = Math.max(4, q.mw * 3.1);

    ctx.strokeStyle = renk;
    ctx.globalAlpha = 0.42;
    ctx.lineWidth = 1.4;
    ctx.beginPath();
    ctx.arc(x, y, r + 5, 0, Math.PI * 2);
    ctx.stroke();

    ctx.globalAlpha = 0.95;
    ctx.fillStyle = renk;
    ctx.beginPath();
    ctx.arc(x, y, Math.max(3.5, r * 0.55), 0, Math.PI * 2);
    ctx.fill();
    ctx.globalAlpha = 1;
  });

  if (odaktakiDeprem && marmaraBolgesiMi(odaktakiDeprem)) {
    const fx = xC(odaktakiDeprem.boylam);
    const fy = yC(odaktakiDeprem.enlem);
    ctx.strokeStyle = '#F2F1ED';
    ctx.lineWidth = 1.8;
    ctx.beginPath();
    ctx.arc(fx, fy, 18, 0, Math.PI * 2);
    ctx.stroke();
    ctx.fillStyle = '#F2F1ED';
    ctx.font = '600 10.5px "IBM Plex Mono", monospace';
    ctx.fillText('Mw ' + odaktakiDeprem.mw.toFixed(1), fx + 12, fy + 4);
  }
}

// 5) YETKİLİ KOMUTA MERKEZİ (admin / 12345)
function yetkiliBasliklar() {
  return {
    'X-Yetkili-Id': yetkiliId,
    'X-Yetkili-Pw': yetkiliPw
  };
}

function filtreSec(f, btn) {
  aktifFiltre = f;
  document.querySelectorAll('#view-yetkili .f-seg').forEach(b => b.classList.remove('active'));
  if (btn) btn.classList.add('active');
  if (yetkiliVeri) yetkiliCagrilariCiz();
}

async function yetkiliDurumYukle() {
  if (aktifRol !== 'YETKILI' || !yetkiliPw) return;
  try {
    const r = await fetch('/api/yetkili-durum', {
      headers: yetkiliBasliklar()
    });
    if (!r.ok) return;
    yetkiliVeri = await r.json();

    document.getElementById('a-kpi-drone').textContent = yetkiliVeri.aktifDrone;
    document.getElementById('a-kpi-mesh').textContent = yetkiliVeri.meshBaglanti;
    document.getElementById('a-kpi-gorulen').textContent = yetkiliVeri.gorulenSayi + yetkiliVeri.yonlendirilenSayi;
    document.getElementById('a-kpi-ekip').textContent = yetkiliVeri.yonlendirilenSayi;

    const simBtn = document.getElementById('btn-admin-sim');
    if (simBtn) {
      if (yetkiliVeri.simulasyonAktif) {
        simBtn.textContent = 'Filoyu İstasyona Döndür (Durdur)';
        simBtn.classList.add('running');
      } else {
        simBtn.textContent = 'Mw 5.0+ Deprem Simüle Et (Filoyu Kaldır)';
        simBtn.classList.remove('running');
      }
    }

    sehirMeshRadariniCiz();
    yetkiliCagrilariCiz();
    yetkiliFiloyuCiz();
    yetkiliLoglariCiz();
  } catch (e) {
    console.error(e);
  }
}

function sehirMeshRadariniCiz() {
  const canvas = document.getElementById('city-mesh-canvas');
  if (!canvas || !yetkiliVeri) return;
  const ctx = canvas.getContext('2d');
  const W = canvas.width;
  const H = canvas.height;

  ctx.clearRect(0, 0, W, H);
  ctx.fillStyle = '#111519';
  ctx.fillRect(0, 0, W, H);

  const tumEnlemler = [yetkiliVeri.minEnlem, yetkiliVeri.maxEnlem, ...yetkiliVeri.cagrilar.map(c => c.enlem)];
  const tumBoylamlar = [yetkiliVeri.minBoylam, yetkiliVeri.maxBoylam, ...yetkiliVeri.cagrilar.map(c => c.boylam)];
  const minLat = Math.min(...tumEnlemler) - 0.008;
  const maxLat = Math.max(...tumEnlemler) + 0.008;
  const minLon = Math.min(...tumBoylamlar) - 0.010;
  const maxLon = Math.max(...tumBoylamlar) + 0.010;

  const xCevir = lon => 54 + ((lon - minLon) / Math.max(0.0001, maxLon - minLon)) * (W - 84);
  const yCevir = lat => H - 34 - ((lat - minLat) / Math.max(0.0001, maxLat - minLat)) * (H - 58);

  ctx.strokeStyle = 'rgba(255, 255, 255, 0.05)';
  ctx.lineWidth = 1;
  ctx.font = '10px "IBM Plex Mono", monospace';
  ctx.fillStyle = '#6E7580';

  for (let i = 0; i <= 6; i++) {
    const gx = 54 + ((W - 84) / 6) * i;
    const lonVal = minLon + ((maxLon - minLon) / 6) * i;
    ctx.beginPath(); ctx.moveTo(gx, 14); ctx.lineTo(gx, H - 24); ctx.stroke();
    ctx.fillText(lonVal.toFixed(3) + 'E', gx - 20, H - 9);
  }
  for (let j = 0; j <= 4; j++) {
    const gy = 18 + ((H - 52) / 4) * j;
    const latVal = maxLat - ((maxLat - minLat) / 4) * j;
    ctx.beginPath(); ctx.moveTo(54, gy); ctx.lineTo(W - 22, gy); ctx.stroke();
    ctx.fillText(latVal.toFixed(3) + 'N', 6, gy + 3);
  }

  const rx = (yetkiliVeri.kapsamaDerece / Math.max(0.0001, maxLon - minLon)) * (W - 84);
  const ry = (yetkiliVeri.kapsamaDerece / Math.max(0.0001, maxLat - minLat)) * (H - 58);
  const rCap = Math.max(26, (rx + ry) / 2);

  yetkiliVeri.dronelar.forEach(d => {
    if (!d.aktif) return;
    const x = xCevir(d.boylam);
    const y = yCevir(d.enlem);
    ctx.fillStyle = 'rgba(91, 155, 184, 0.09)';
    ctx.strokeStyle = 'rgba(91, 155, 184, 0.28)';
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.arc(x, y, rCap, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();
  });

  ctx.strokeStyle = 'rgba(91, 155, 184, 0.45)';
  ctx.lineWidth = 1.25;
  yetkiliVeri.meshHatlar.forEach(([i, j]) => {
    const d1 = yetkiliVeri.dronelar[i];
    const d2 = yetkiliVeri.dronelar[j];
    if (!d1 || !d2) return;
    ctx.beginPath();
    ctx.moveTo(xCevir(d1.boylam), yCevir(d1.enlem));
    ctx.lineTo(xCevir(d2.boylam), yCevir(d2.enlem));
    ctx.stroke();
  });

  yetkiliVeri.cagrilar.forEach(c => {
    const cx = xCevir(c.boylam);
    const cy = yCevir(c.enlem);
    ctx.strokeStyle = 'rgba(73, 160, 120, 0.65)';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.arc(cx, cy, 13, 0, Math.PI * 2);
    ctx.stroke();

    ctx.fillStyle = '#49A078';
    ctx.beginPath();
    ctx.arc(cx, cy, 5.5, 0, Math.PI * 2);
    ctx.fill();

    ctx.fillStyle = '#F2F1ED';
    ctx.font = '600 10.5px "IBM Plex Mono", monospace';
    ctx.fillText(c.kod + ' · ' + c.kanGrubu, cx + 10, cy - 4);
  });

  yetkiliVeri.dronelar.forEach(d => {
    let dx = xCevir(d.boylam);
    let dy = yCevir(d.enlem);
    // Merkez istasyonda bekleyen yedek dronelarin etiketleri ust uste binmesin
    if (!d.aktif && d.id === 'DR-17') { dx -= 20; dy -= 4; }
    if (!d.aktif && d.id === 'DR-18') { dx += 20; dy += 4; }
    ctx.fillStyle = d.aktif ? '#5B9BB8' : '#58606A';
    ctx.fillRect(dx - 4.5, dy - 4.5, 9, 9);
    ctx.strokeStyle = '#F2F1ED';
    ctx.lineWidth = 1;
    ctx.strokeRect(dx - 4.5, dy - 4.5, 9, 9);

    ctx.fillStyle = 'rgba(17, 21, 25, 0.85)';
    ctx.fillRect(dx - 16, dy - 18, 32, 11);
    ctx.fillStyle = '#C5CBD3';
    ctx.font = '500 9.5px "IBM Plex Mono", monospace';
    ctx.fillText(d.id, dx - 14, dy - 9);
  });
}

function yetkiliCagrilariCiz() {
  const el = document.getElementById('cagri-listesi');
  let liste = yetkiliVeri.cagrilar;
  if (aktifFiltre === 'BEKLEYEN') liste = liste.filter(c => c.durum === 'GPS Sinyali Görüldü');
  if (aktifFiltre === 'YONLENEN') liste = liste.filter(c => c.durum === 'Ekip Yönlendirildi');

  if (!liste.length) {
    el.innerHTML = `<div style="padding:32px;text-align:center;color:var(--fg-2);font-size:13px">Henüz Mesh droneları tarafından yakalanıp merkeze iletilen bir sinyal yok.</div>`;
    return;
  }

  el.innerHTML = liste.map(c => {
    const ekipYolda = c.durum === 'Ekip Yönlendirildi';
    const yasBilgi = c.yas > 0 ? `${c.yas} Yaş` : 'Yaş Belirtilmedi';
    return `
      <div class="q-row seen">
        <div>
          <div class="q-top">
            <span class="q-code">${esc(c.kod)}</span>
            <span class="q-name">${esc(c.ad)}</span>
            <span class="tag-chip red-soft">KAN: ${esc(c.kanGrubu)}</span>
            <span class="tag-chip neutral">${esc(yasBilgi)}</span>
          </div>
          <div class="q-address">${esc(c.acikAdres)}</div>
          <div class="q-telemetry">
            <span>GPS ${esc(c.koordinat)}</span>
            <span>KAT: ${esc(c.kat)}</span>
            <span>YAKALAYAN: ${esc(c.drone)}</span>
            <span>SAAT: ${esc(c.saat)}</span>
          </div>
          <div class="q-note"><strong>Sağlık / Durum:</strong> ${esc(c.saglikNotu)} — ${esc(c.aciklama)}</div>
        </div>
        <div class="q-actions">
          <span class="tag-chip green">${esc(c.durum)}</span>
          ${!ekipYolda
            ? `<button class="btn-row-action" onclick="yetkiliEkipYonlendir('${esc(c.kod)}')">Kurtarma Ekibi Yönlendir</button>`
            : ''}
        </div>
      </div>
    `;
  }).join('');
}

function yetkiliFiloyuCiz() {
  const kutu = document.getElementById('drone-grid');
  kutu.innerHTML = yetkiliVeri.dronelar.map(d => {
    const pilRenk = d.kritik ? '#D9483B' : (d.pil <= 45 ? '#D49B35' : '#49A078');
    return `
      <div class="fleet-row">
        <div>
          <strong>${esc(d.ad)}</strong>
          <div class="fleet-row-meta">${esc(d.koordinat)} · ${d.aktif ? 'DEVRİYEDE' : 'HAZIR'}</div>
        </div>
        <div style="display:flex;align-items:center;gap:8px">
          <span class="mono-muted" style="color:${pilRenk}">${d.pil}%</span>
          <button class="btn-row-action" onclick="yetkiliDroneKomut('${esc(d.id)}', 'pil')">-25%</button>
          <button class="btn-row-action" onclick="yetkiliDroneKomut('${esc(d.id)}', 'sarj')">Şarj</button>
        </div>
      </div>
    `;
  }).join('');
}

function yetkiliLoglariCiz() {
  const kutu = document.getElementById('log-stream');
  kutu.innerHTML = yetkiliVeri.loglar.map(s => {
    const yakalandi = s.includes('YAKALANDI') || s.includes('YENİ İHBAR');
    return `<div class="log-row ${yakalandi ? 'good' : ''}">${esc(s)}</div>`;
  }).join('');
}

async function yetkiliSimulasyonDegistir() {
  if (aktifRol !== 'YETKILI') return;
  try {
    const suAnAktif = yetkiliVeri && yetkiliVeri.simulasyonAktif;
    const islem = suAnAktif ? 'durdur' : 'baslat';
    const r = await formPost('/api/simulasyon', { islem }, yetkiliBasliklar());
    toastGoster(r.mesaj);
    await yetkiliDurumYukle();
  } catch (e) {
    toastGoster(e.message, true);
  }
}

async function yetkiliEkipYonlendir(kod) {
  try {
    const r = await formPost('/api/ekip-yonlendir', { kod }, yetkiliBasliklar());
    toastGoster(r.mesaj);
    await yetkiliDurumYukle();
  } catch (e) {
    toastGoster(e.message, true);
  }
}

async function yetkiliDroneKomut(droneId, islem) {
  try {
    const r = await formPost('/api/drone-islem', { droneId, islem }, yetkiliBasliklar());
    toastGoster(r.mesaj);
    await yetkiliDurumYukle();
  } catch (e) {
    toastGoster(e.message, true);
  }
}

// 6) PERİYODİK ARKA PLAN SENKRONİZASYONU
async function periyodikYenile() {
  try {
    const url = '/api/genel-durum' + (sonGonderilenKod ? ('?kod=' + encodeURIComponent(sonGonderilenKod)) : '');
    const r = await fetch(url);
    if (r.ok) {
      const g = await r.json();
      const authDrone = document.getElementById('auth-kpi-drone');
      const authMesh = document.getElementById('auth-kpi-mesh');
      const cDrone = document.getElementById('c-kpi-drone');
      const cMesh = document.getElementById('c-kpi-mesh');
      if (authDrone) authDrone.textContent = g.aktifDrone;
      if (authMesh) authMesh.textContent = g.meshBaglanti;
      if (cDrone) cDrone.textContent = g.aktifDrone;
      if (cMesh) cMesh.textContent = g.meshBaglanti;

      const alarmBanner = document.getElementById('sos-alarm-banner');
      const sosBtn = document.getElementById('btn-sos-submit');
      if (alarmBanner) alarmBanner.classList.toggle('hidden', !!g.simulasyonAktif);
      if (sosBtn) sosBtn.disabled = !g.simulasyonAktif;

      if (sonGonderilenKod && g.cagriDurumu) {
        pozitifKartiGuncelle(sonGonderilenKod, g.cagriDurumu, g.yakalayanDrone || '-', g.pozitifMesaj);
      }
    }
  } catch (ignored) {}

  if (aktifRol === 'YETKILI' && aktifGorunum === 'yetkili') {
    await yetkiliDurumYukle();
  }
}

istanbulDepremleriCek(false);
periyodikYenile();
setInterval(periyodikYenile, 1100);
setInterval(() => istanbulDepremleriCek(false), 60000);
