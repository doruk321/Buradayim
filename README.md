# Buradayim

Dogus Universitesi Meslek Yuksekokulu
Bilgisayar Programciligi - Nesne Tabanli Programlama Donem Projesi
Danisman: Ogr. Gorevlisi Hasan BALCI

## Proje Hakkinda
Buradayim, Istanbul merkezli olasi bir depremde karasal baz istasyonlari devre disi kaldiginda afetzedelerin GPS konumunu, acik adresini, kat bilgisini ve saglik bilgilerini (yas, kan grubu, kronik hastalik) yetkili kurtarma merkezine ulastirmak icin gelistirilmis bir Java projesidir.

Deprem yokken dronelar istasyonda bekler ve acil bildirim gonderimi kapali durur. Mw 5.0 ve uzeri bir depremde veya yetkili panelinden simulasyon baslatildiginda 16 tarayici drone havalanarak Istanbul uzerinde hareketli Mesh agi kurar. Vatandaslar kayitli hesaplariyla veya deprem aninda Misafir Girisi ile konum bildirebilir.

## Ozellikler
- Yetkili girisi (admin / 12345) ile 18 drone Mesh radari ve dusen ihbar yonetimi
- Vatandas kayit ve giris ekrani (yas, kan grubu, kronik hastalik bilgileri)
- Hesabi olmayanlar icin tek tikla acil Misafir Girisi
- Tarayicidan canli GPS koordinati ve OpenStreetMap uzerinden acik sokak adresi
- Kandilli, AFAD, EMSC ve USGS kaynaklarindan canli Istanbul ve Marmara deprem takibi
- Pil %20 altina dusen dronelarin sarja cekilip yedek drone (DR-17 / DR-18) kaldirilmasi
- Hatali yas, kat veya GPS girislerinde try-catch ile hata yakalama ve 7 otomatik birim testi

## Dosya Yapisi
src/com/buradayim/
  model/Kullanici.java
  model/Vatandas.java
  model/Cihaz.java
  model/BazDrone.java
  model/YardimCagrisi.java
  model/DepremKaydi.java
  servis/SistemYoneticisi.java
  sunucu/WebSunucu.java
  test/TestCalistirici.java
  Main.java

web/
  index.html
  style.css
  app.js

## Calistirma
Projeyi derlemek, 7 birim testini calistirmak ve web arayuzunu acmak icin proje klasorundeki calistir.bat dosyasina cift tiklamaniz yeterlidir. Uygulama http://localhost:8090 adresinde acilir.

## Demo Giris Bilgileri
Yetkili Komuta: admin / 12345
Ornek Vatandas: ayse / 1234
Misafir Girisi: Giris ekranindaki Misafir Olarak Acil Giris Yap butonu

## Hazirlayanlar
202407012152 - Bahadir Karasu
202407012153 - Doruk Ulas Yildiz
202407012110 - Adnan Alperen Ustun
