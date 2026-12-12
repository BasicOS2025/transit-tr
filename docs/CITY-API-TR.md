# Transit TR v2.4.0 — Şehirler ve API uç noktaları

[English](CITY-API-EN.md) · [Geliştirici belgeleri](DEVELOPER.md)

Kaynak referansı: `d40bbd685d4dad24b58458c7c826c4ce81ddb8fc`. Bu doküman kaynakta bulunan çağrı yollarının envanteridir; canlı çalışma, açık API statüsü, erişim yetkisi veya yeniden dağıtım izni belgesi değildir. 87 şehir/işletme kaydı (seçicide 60, gizli/eski 27) Android CityRegistry üzerinden çıkarılmıştır. İlçeler ve işletmeler ayrı kayıtlardır; il sayısı değildir. Web ve diğer istemcilerin kapsamı farklı olabilir. Bu çalışma sağlayıcılara canlı istek göndermemiştir.

## 1. Transit TR HTTP API v2

Yerel geliştirme: depo kökünde `npm run web:start`, varsayılan `http://127.0.0.1:8080`. Vercel istemci yolu `/api/v2/<route>`. Aşağıdaki yollar [server.mjs](../web-service/server.mjs) üzerinden okunmuştur. Tüm örnek kimlikler yer tutucudur. GET aksi belirtilmedikçe; şehir verilmezse varsayılan 0. `cities` kullanılabilir listeden döner, ancak sağlayıcının o anda çalışmasını ispatlamaz.

| Yol | Parametreler | İşlev / kaynak |
|---|---|---|
| `/api/v2/health` | — | Hizmet durumu |
| `/api/v2/cities` | — | Şehir/işletme kayıtları |
| `/api/v2/live` | city, stop, line?, direction? | Durak varışı ve mevcut kaynak konumları; İstanbul 45 sn, diğerleri 15 sn cache |
| `/api/v2/catalog` | city, kind=routes/stops, q, offset | Hat/durak araması; sayfa ve arama doğrulaması |
| `/api/v2/nearby` | city, lat, lon | Yakın durak; 60 sn cache |
| `/api/v2/route` | city, line, direction?, variant? | Hat güzergâhı; 1 saat cache |
| `/api/v2/journey` | city, line, kind=bus/rail, variant?, direction? | Sıralı navigasyon durakları; 5 dk cache |
| `/api/v2/rail` | city, line | Raylı ağ ve model |
| `/api/v2/stop-times` | city, stop | Planlı kalkışlar; canlı ETA değil |
| `/api/v2/schedule` | line, refresh? | EGO tarife |
| `/api/v2/izban-times` | from, to | İZBAN istasyon çifti tarifesi; 5 dk cache |
| `/api/v2/statuses` | — | Metro İstanbul duyuruları; 60 sn cache |
| `/api/v2/sync` | GET durum, POST başlat, POST cancel=1 | EGO tarife eşitleme |
| `/api/v2/offline-manifest` | city? | Katalog paket meta verileri |
| `/api/v2/offline` | city | Sıkıştırılmış katalog; mevcut paket yoksa 404 |

Örnekler (yerel Transit TR servisi; gerçek sağlayıcı sorgusu yapmadan önce kaynak iznini kontrol edin):
```sh
curl 'http://127.0.0.1:8080/api/v2/cities'
curl 'http://127.0.0.1:8080/api/v2/catalog?city=0&kind=stops&q=Kizilay&offset=0'
curl 'http://127.0.0.1:8080/api/v2/offline-manifest?city=3'
```

`live`: stop 1–8 rakam, Ankara tam 5 hane. Hat kodu ve yönü katalogdan alın; route variant ile görünen line kodu aynı olmak zorunda değildir. HTTP 400 geçersiz girdi, 404 kaynak/paket yok, servis hatası veya boş sonuç canlı sefer yokluğu kanıtı değildir. Vercel proxy ve Go v1 hizmeti farklı katmanlardır.

## 2. Sağlayıcı uç noktaları

Aşağıda tam temel URL ve yola eklenen parametreler verilmiştir. Süslü parantezler yer tutucudur. Mobil uygulama servisleri için yalnız kaynakta görülen **veri** yolları belgelenmiştir; kimlik bilgileri, token üretimi, imza oluşturma, özel başlık değerleri ve erişim engeli aşma yöntemleri yayımlanmaz. Yetkili erişim ve izin yoksa uç noktaları çağırmayın.

### Ankara — EGO (0)

Kaynak: EgoMobile.java, EgoRealtime.java, EgoRailClient.java, EgoSchedule.java

| Yöntem | URL / yol | Veri |
|---|---|---|
| GET | `https://egocptsrvand.ego.gov.tr/mblSrv14/service.asp?FNC=Otobusler&VER=3.1.0&LAN=tr&DURAK={stop}` | Tüm hatlar, mobil durak sonucu |
| GET | `https://egocptsrvand.ego.gov.tr/mblSrv14/service.asp?FNC=Otobus&VER=3.1.0&LAN=tr&DURAK={stop}&HAT={line}` | Seçili hat |
| GET | `https://egocptngapi.ego.gov.tr/api/arrivals?stopId={stop}` | Durak ETA |
| GET | `https://egocptsrvand.ego.gov.tr/hibrit/action.asp?FNC=DuraklardanGecisSaatleri&HAT={line}` | Raylı tarife |
| GET | `https://www.ego.gov.tr/hareketsaatleri?hat_no={line}` | Resmî HTML tarife ve sıralı durak |

GPS ve varış ayrı kaynaklardan birleştirilir. Mobil table kaydında arac_no, hat_kisa_kod/hat_no, lat/lng, konum_tarihi, saniye bulunabilir. arac_no=- tarife kaydıdır; 999000 ve üzeri saniye geçmiş aracı gösterebilir. Yeni arrivals başarısızsa mevcut mobil sonuç kaynak uyarısıyla kullanılabilir. Durak 5 hanelidir. Haftalık trafik araştırması ayrı izinli akıştır; bu uçlar tam filo feed'i olarak belgelenmez.

### İstanbul — İETT (1)

Kaynak: IettClient.java, RouteRepository.java

| Yöntem | URL / yol | Veri |
|---|---|---|
| GET | `https://otobusum.metkm.win/v1/stop/{stop}/arrivals?city=istanbul` | Durak varış |
| GET | `https://otobusum.metkm.win/v1/stop/{stop}?city=istanbul` | Durak hat bilgisi |
| GET | `https://otobusum.metkm.win/v1/route-stops/{line}?direction={direction}&city=istanbul` | Sıralı durak |
| GET | `https://otobusum.metkm.win/v1/routes/{line}?city=istanbul` | Geometri |
| GET | `https://otobusum.metkm.win/v1/bus-locations/{line}?city=istanbul` | Filo konumu yedeği |
| POST SOAP | `https://api.ibb.gov.tr/iett/FiloDurum/SeferGerceklesme.asmx` | GetHatOtoKonum_json; HatKodu |
| GET | `https://api.ibb.gov.tr/MetroIstanbul/api/MetroMobile/V2/GetServiceStatuses` | Metro duyuruları |

Otobüsüm Anlık üçüncü taraf hizmetidir; resmi İETT API'si diye etiketlenmez. SOAP filo verisi durak ETA'sı değildir. G/D yönünü ve sıralı durak eşleşmesini koruyun. Yerel geometri fallback'i şematik olabilir.

### İzmir — ESHOT / İZBAN (2)

Kaynak: EshotClient.java, TrackingClient.java

| Yöntem | URL / yol | Veri |
|---|---|---|
| GET | `https://appapi.eshot.gov.tr/api/Transportation/getVehiclesByStationCode/{stop}` | Mobil durak varışları |
| GET | `https://openapi.izmir.bel.tr/api/iztek/duragayaklasanotobusler/{stop}` | Açık servis yedeği |
| GET | `https://openapi.izmir.bel.tr/api/izban/sefersaatleri/{from}/{to}` | İZBAN saatleri |

Mobil cevap data dizisinde lineCode, durationToTarget, targetStationId, currentLocation, gpsTime olabilir. Açık servis KalanDurakSayisi dakika değildir; KoorX/KoorY koordinat eşlemesine dikkat edilir. Resmî CSV ve lisans için SOURCES-v1.md. Mobil veri yolu yetkili erişim gerektirebilir.

### Konya — ATUS (6)

Kaynak: KonyaClient.java, TrackingClient.java

| Yöntem | URL / yol | Veri |
|---|---|---|
| POST | `https://atus-api.konya.bel.tr/api/AtusService/atusTahmin` | durakNo — Durak ETA |
| POST | `https://atus-api.konya.bel.tr/api/AtusService/getAracBilgi` | aracNo — Araç konumu |

Data dizisinde ARAC_NO, HAT_NO, HAT_ADI, TAHMINI_SURE; konumda SON_ENLEM, SON_BOYLAM, TARIHSAAT. Android ilk 12, web ilk 8 farklı araç için GPS sorgusu sınırı kullanır. Durak kimliği kısa olabilir. Kısıtlı erişim değerleri paylaşılmaz.

### Kentkart — Kocaeli (3), Antalya (8), 2001–2019

Kaynak: KentClient.java, NetworkCatalog.java

| Yöntem | URL / yol | Veri |
|---|---|---|
| GET | `https://service.kentkart.com/rl1/api/v2.0/city` | Bölge dizini |
| GET | `https://service.kentkart.com/rl1/api/trip/search?keyword={q}&region={region}&authType=4` | Hat/durak |
| GET | `https://service.kentkart.com/rl1/api/bus/closest?busStopId={stop}&region={region}&authType=4` | Durak araçları |
| GET | `https://service.kentkart.com/rl1/api/v2.0/route/info?displayRouteCode={line}&direction=0&resultType=111111&shapeId=&busStopId=&region={region}&authType=4` | Güzergâh |
| GET | `https://service.kentkart.com/rl1/api/stop/closest?lat={lat}&lng={lon}&region={region}&authType=4` | Yakın duraklar |
| GET | `https://service.kentkart.com/rl1/web/nearest/bus` | Antalya alternatif web yolu |
| GET | `https://service.kentkart.com/rl1/web/pathInfo` | Antalya alternatif geometri |

Kocaeli region=004, Antalya=026; diğer Kentkart kayıtlarının region değeri şehir dizininden isim eşleşmesiyle bulunur, Transit TR city ID değildir. Belirsiz eşleşmede hata verilir. routeList, stopList, pathList, pointList, busStopList kullanılır. Antalya özel web yolları ek yetkilendirme/sürüm koşullarına bağlıdır; bunları taklit etme talimatı verilmez. Rota ilk pathList varyantıyla sınırlı olabilir.

### ASİS — Aydın (7), 1000-series

Kaynak: AsisCityClient.java, CityRegistry.java

| Yöntem | URL / yol | Veri |
|---|---|---|
| GET | `https://webservice.akillibiletim.com/AbysCoreApiv2/Avl/Get/StationApproachingVehicles?StationId={stop}` | Durak ETA |
| POST | `https://webservice.akillibiletim.com/AbysCoreApiv2/StationRemainingTime` | stopId — ETA fallback (restricted) |
| POST | `https://webservice.akillibiletim.com/AbysCoreApiv2/RealTimeData` | RouteCode — Filo konumu |
| GET | `https://webservice.akillibiletim.com/AbysCoreApiv2/Avl/Get/RouteByRouteId?RouteIds={routeId}` | Hat varyantı, geometri |
| GET | `https://webservice.akillibiletim.com/AbysCoreApiv2/Avl/Get/RouteVariantStations?RouteVariantId={variantId}` | Sıralı duraklar |

İşletme kodu CityRegistry.asisCode; şehir kayıt tablosunda aşağıdadır. Aydın 7 kimliğine rağmen işletme kodu 9. Katalog city-catalog-{city}.dbz; görünür hat kodu, originalCode, routeCode ve variant ID birbirinden ayrıdır. Result.Route veya Result dizisi, geometri için RouteVariants/Geom, routeVariantStops kullanılır. İstekler yetkili bağlam ister; gizli/eski kayıtlar aktif destek iddiası değildir. Iğdır kayıtlıdır ancak anahtar/katalog/ETA kullanılabilirliği doğrulanmadı.

### Bursa — BursaKart / BURULAŞ (9)

Kaynak: BursaClient.java

| Yöntem | URL / yol | Veri |
|---|---|---|
| POST | `https://bursakartcoreapi.abys-web.com/alm/get/searchrouteandstations` | queryParam — Hat/durak arama |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/nearstations?latitude={lat}&longitude={lon}&radius=2000&count=50` | Yakın duraklar |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/stationbyid?StationId={stop}` | Durak bilgisi |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/smartstationinfo?StopId={stop}` | Durak varışları |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/routevehiclelocations?RouteNo={routeNo}` | Filo konumları |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/routecoordinate?routeNo={routeNo}` | Geometri |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/routestations?RouteNo={routeNo}` | Sıralı durak |

Görünen routeCode ile sayısal routeNo farklıdır. result, stations, routeCoordinates; varışlarda licencePlate, vehicleLat/vehicleLng, realTime gibi alanlar kullanılır. Filo ve durak sonuçları ayrı tutulur. Kaynakta yetkilendirme vardır; değerleri belgelenmez.

### Kayseri (10)

Kaynak: GtfsRealtime.java, TransitActivity.java; tools/kayseri_catalog.py

| Yöntem | URL / yol | Veri |
|---|---|---|
| GET | `https://www.kayseriulasim.com/hatlar/otobus` | Resmî hat sayfası, katalog araştırması |
| GET | `{authorized-gtfs-rt-https-url}` | Kullanıcı tanımlı GTFS-RT |

Sabit doğrulanmış Kayseri canlı API adresi kaynakta yoktur. Kullanıcı tarafından geçerli HTTPS feed yapılandırılmadıysa canlı takip başlatılmaz. GTFS-RT protobuf feed'i uygun GTFS stop/route kimlikleriyle eşleşmelidir. Resmî site HTML denetimi canlı konum değildir.

## 3. Tüm şehir / işletme kayıtları

Aşağıdaki tablo her kayıt için Transit TR API şehir parametresi, upstream ailesi ve bölge/işletme kimliğini verir. Kentkart dinamik bölgelerinde sayısal değer tahmin edilmemiştir. ASİS'te işletme kodu aynı API yolu ailesini seçer; tek tek yeni URL uydurulmamıştır. Her satır için canlı sorgu yolu `/api/v2/live?city=<ID>&stop={stop}` biçimindedir; bu yolun desteklendiği veya anlık sonuç döndüreceği garanti edilmez.

| ID | Şehir/işletme | API ailesi | Upstream bölge/işletme | Seçici | Transit TR canlı yolu |
|---:|---|---|---|---|---|
| 0 | Ankara | ego | — | kayıtlı | `/api/v2/live?city=0&stop={stop}` |
| 1 | İstanbul | iett | — | kayıtlı | `/api/v2/live?city=1&stop={stop}` |
| 2 | İzmir | eshot | — | kayıtlı | `/api/v2/live?city=2&stop={stop}` |
| 6 | Konya | atus | — | kayıtlı | `/api/v2/live?city=6&stop={stop}` |
| 3 | Kocaeli | kent | 004 | kayıtlı | `/api/v2/live?city=3&stop={stop}` |
| 7 | Aydın | asis | 9 | kayıtlı | `/api/v2/live?city=7&stop={stop}` |
| 8 | Antalya | kent | 026 | kayıtlı | `/api/v2/live?city=8&stop={stop}` |
| 9 | Bursa | bursa | — | kayıtlı | `/api/v2/live?city=9&stop={stop}` |
| 10 | Kayseri | kayseri-public | — | kayıtlı | `/api/v2/live?city=10&stop={stop}` |
| 2001 | Adana | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2001&stop={stop}` |
| 2002 | Alanya | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2002&stop={stop}` |
| 2003 | Alaplı | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2003&stop={stop}` |
| 2004 | Burdur | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2004&stop={stop}` |
| 2005 | Çanakkale | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2005&stop={stop}` |
| 2006 | Düzce | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2006&stop={stop}` |
| 2007 | Edirne | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2007&stop={stop}` |
| 2008 | Ereğli (Zonguldak) | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2008&stop={stop}` |
| 2009 | Isparta | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2009&stop={stop}` |
| 2010 | Kırklareli | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2010&stop={stop}` |
| 2011 | Lüleburgaz | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2011&stop={stop}` |
| 2012 | Mardin | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2012&stop={stop}` |
| 2013 | Muğla | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2013&stop={stop}` |
| 2014 | Niğde | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2014&stop={stop}` |
| 2015 | Ordu | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2015&stop={stop}` |
| 2016 | Osmaniye | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2016&stop={stop}` |
| 2017 | Safranbolu | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2017&stop={stop}` |
| 2018 | Sivas | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2018&stop={stop}` |
| 2019 | Yozgat | kent-public | dinamik | kayıtlı | `/api/v2/live?city=2019&stop={stop}` |
| 1002 | Adıyaman | asis | 2 | kayıtlı | `/api/v2/live?city=1002&stop={stop}` |
| 1203 | Afyon | asis | 203 | gizli/eski | `/api/v2/live?city=1203&stop={stop}` |
| 1152 | Afyon-Çobanlar | asis | 152 | gizli/eski | `/api/v2/live?city=1152&stop={stop}` |
| 1154 | Afyon-İscehisar | asis | 154 | gizli/eski | `/api/v2/live?city=1154&stop={stop}` |
| 1004 | Ağrı | asis | 4 | kayıtlı | `/api/v2/live?city=1004&stop={stop}` |
| 1172 | Ağrı - Doğubeyazıt | asis | 172 | gizli/eski | `/api/v2/live?city=1172&stop={stop}` |
| 1173 | Ağrı-Patnos | asis | 173 | gizli/eski | `/api/v2/live?city=1173&stop={stop}` |
| 1141 | Ankara - Teiaş | asis | 141 | kayıtlı | `/api/v2/live?city=1141&stop={stop}` |
| 1010 | Balıkesir | asis | 10 | kayıtlı | `/api/v2/live?city=1010&stop={stop}` |
| 1074 | Bartın | asis | 74 | gizli/eski | `/api/v2/live?city=1074&stop={stop}` |
| 1072 | Batman | asis | 72 | kayıtlı | `/api/v2/live?city=1072&stop={stop}` |
| 1188 | Batman Beşiri | asis | 188 | gizli/eski | `/api/v2/live?city=1188&stop={stop}` |
| 1175 | Bayburt Belediyesi | asis | 175 | kayıtlı | `/api/v2/live?city=1175&stop={stop}` |
| 1012 | Bingöl | asis | 12 | gizli/eski | `/api/v2/live?city=1012&stop={stop}` |
| 1192 | Cizre Koop. | asis | 192 | gizli/eski | `/api/v2/live?city=1192&stop={stop}` |
| 1105 | Çanakkkale - Umurbey | asis | 105 | gizli/eski | `/api/v2/live?city=1105&stop={stop}` |
| 1019 | Çorum | asis | 19 | kayıtlı | `/api/v2/live?city=1019&stop={stop}` |
| 1020 | Denizli | asis | 20 | kayıtlı | `/api/v2/live?city=1020&stop={stop}` |
| 1021 | Diyarbakır | asis | 21 | kayıtlı | `/api/v2/live?city=1021&stop={stop}` |
| 1023 | Elazığ | asis | 23 | kayıtlı | `/api/v2/live?city=1023&stop={stop}` |
| 1024 | Erzincan | asis | 24 | kayıtlı | `/api/v2/live?city=1024&stop={stop}` |
| 1113 | Gölhisar | asis | 113 | gizli/eski | `/api/v2/live?city=1113&stop={stop}` |
| 1029 | Gümüşhane | asis | 29 | gizli/eski | `/api/v2/live?city=1029&stop={stop}` |
| 1129 | Gümüşhane-ÖHO | asis | 129 | gizli/eski | `/api/v2/live?city=1129&stop={stop}` |
| 1030 | Hakkari | asis | 30 | kayıtlı | `/api/v2/live?city=1030&stop={stop}` |
| 1031 | Hatay | asis | 31 | kayıtlı | `/api/v2/live?city=1031&stop={stop}` |
| 1076 | Iğdır | asis | 76 | kayıtlı | `/api/v2/live?city=1076&stop={stop}` |
| 1078 | Karabük | asis | 78 | kayıtlı | `/api/v2/live?city=1078&stop={stop}` |
| 1070 | Karaman | asis | 70 | gizli/eski | `/api/v2/live?city=1070&stop={stop}` |
| 1037 | Kastamonu | asis | 37 | kayıtlı | `/api/v2/live?city=1037&stop={stop}` |
| 1071 | Kırıkkale | asis | 71 | kayıtlı | `/api/v2/live?city=1071&stop={stop}` |
| 1040 | Kırşehir | asis | 40 | gizli/eski | `/api/v2/live?city=1040&stop={stop}` |
| 1043 | Kütahya | asis | 43 | kayıtlı | `/api/v2/live?city=1043&stop={stop}` |
| 1044 | Malatya | asis | 44 | kayıtlı | `/api/v2/live?city=1044&stop={stop}` |
| 1140 | Malatya-Akçadağ | asis | 140 | gizli/eski | `/api/v2/live?city=1140&stop={stop}` |
| 1171 | Muş - S.S.51 Koop. | asis | 171 | kayıtlı | `/api/v2/live?city=1171&stop={stop}` |
| 1049 | Muş - S.S.55 Koop. | asis | 49 | gizli/eski | `/api/v2/live?city=1049&stop={stop}` |
| 1191 | Nijerya - Uyo | asis | 191 | gizli/eski | `/api/v2/live?city=1191&stop={stop}` |
| 1054 | Sakarya | asis | 54 | kayıtlı | `/api/v2/live?city=1054&stop={stop}` |
| 1055 | Samsun | asis | 55 | kayıtlı | `/api/v2/live?city=1055&stop={stop}` |
| 1056 | Siirt | asis | 56 | gizli/eski | `/api/v2/live?city=1056&stop={stop}` |
| 1143 | Silopi | asis | 143 | gizli/eski | `/api/v2/live?city=1143&stop={stop}` |
| 1132 | Sivas-Divriği | asis | 132 | gizli/eski | `/api/v2/live?city=1132&stop={stop}` |
| 1063 | Şanlıurfa | asis | 63 | kayıtlı | `/api/v2/live?city=1063&stop={stop}` |
| 1073 | Şırnak | asis | 73 | kayıtlı | `/api/v2/live?city=1073&stop={stop}` |
| 1153 | Şırnak - Cizre | asis | 153 | gizli/eski | `/api/v2/live?city=1153&stop={stop}` |
| 1106 | Tekirdağ | asis | 106 | kayıtlı | `/api/v2/live?city=1106&stop={stop}` |
| 1061 | Trabzon | asis | 61 | kayıtlı | `/api/v2/live?city=1061&stop={stop}` |
| 1062 | Tunceli | asis | 62 | gizli/eski | `/api/v2/live?city=1062&stop={stop}` |
| 1110 | Turhal | asis | 110 | gizli/eski | `/api/v2/live?city=1110&stop={stop}` |
| 1107 | Üzümören | asis | 107 | gizli/eski | `/api/v2/live?city=1107&stop={stop}` |
| 1065 | Van | asis | 65 | kayıtlı | `/api/v2/live?city=1065&stop={stop}` |
| 1077 | Yalova | asis | 77 | kayıtlı | `/api/v2/live?city=1077&stop={stop}` |
| 1150 | Yalova - Subaşı | asis | 150 | kayıtlı | `/api/v2/live?city=1150&stop={stop}` |
| 1174 | Yalova - Taşköprü | asis | 174 | kayıtlı | `/api/v2/live?city=1174&stop={stop}` |
| 1157 | Yalova - Tavşanlı | asis | 157 | kayıtlı | `/api/v2/live?city=1157&stop={stop}` |
| 1133 | Yalova-Çınarcık | asis | 133 | gizli/eski | `/api/v2/live?city=1133&stop={stop}` |
| 1104 | Zile | asis | 104 | kayıtlı | `/api/v2/live?city=1104&stop={stop}` |
| 1170 | Zonguldak-Kilimli | asis | 170 | gizli/eski | `/api/v2/live?city=1170&stop={stop}` |

## 4. Katalog, doğrulama ve teşhis

Android CityCatalogOTA için depo yolu `data/catalog-ota/`, GitHub Contents API ve raw HTTPS üzerinden seçili şehir paketleri; yerel `catalog-ota-{city}.gz`. 1 MiB sıkıştırılmış ve 4 MiB açılmış sınırı. Web manifest ve offline yolları yukarıda. Paket yoksa yerel fallback kullanılabilir. Tüm şehirlerin tam durak/hat ve yön kapsamı doğrulanmış değildir.

Sırayla kontrol edin: şehir kimliği → katalog stopId → görünen hat/gerçek route ID → yön/varyant → kaynak zaman damgası → ETA türü → hata/boş liste. `JourneyData.Vehicle` içinde etaSeconds saniye, observedAt Unix ms, lat/lon derece, unknown -1/NaN. GPS konumu tek başına ETA değildir; tarifeyi canlı diye göstermeyin. 401/403 için erişim yetkisi kontrolü, 429 için geri çekilme, 5xx için kaynak hatası ve sınırlı yeniden deneme. Anahtar, token, özel başlık, ham kişisel konum ve kimlik doğrulama materyali loglanmamalı.

Kaynak: [CityRegistry](../android-legacy/src/org/transittr/CityRegistry.java), [TrackingClient](../android-legacy/src/org/transittr/TrackingClient.java), [NetworkCatalog](../android-legacy/src/org/transittr/NetworkCatalog.java), [web transport](../web-service/transport.mjs), [web journeys](../web-service/journeys.mjs), [Sources](SOURCES-v1.md), [ASIS geçmiş durum](ASIS-CITIES-v140.md), [kaynak izin incelemesi](../legal/README.md).

## 5. Android v2.4.0 doğrudan kaynak erişimi

Android telefon, Wear ve TV ortak yerel Java bağdaştırıcıları kullanır. EGO, ESHOT, ATUS, Kentkart, ASİS ve BursaKart sorguları kaynak servislerine yönelir; İETT filo için resmî SOAP, durak ETA ve güzergâh için mevcut Otobüsüm Anlık üçüncü taraf hizmetini kullanır. Bu üçüncü taraf yol için doğrulanmış belediye eşdeğeri belirlenmeden değiştirilmemiştir. Android çalışma zamanı sabit Transit TR Vercel API adresi kullanmaz. Kayseri için yetkili yapılandırılmış GTFS-RT gerekir. GitHub katalog güncellemeleri, OpenStreetMap, yaya ve hava servisleri bağımsızdır. Web/PWA ve eski iOS/Windows istemcileri ayrı HTTP API kullanmaya devam edebilir. `tests/android_direct_sources_test.py` üretim Android kaynaklarında sabit proxy adresi ve bağdaştırıcı bağlantılarını kontrol eder; canlı ağ testi değildir.

## 6. Web v2.4.0 doğrudan sağlayıcı katmanı

Vercel üzerindeki aynı origin `/api/v2/[route]` fonksiyonu artık `web-service/server.mjs` içindeki `handleRequest` ve mevcut `transport.mjs` bağdaştırıcılarını doğrudan çalıştırır; ikinci bir Vercel dağıtımına aktarım ve bypass secret gereksinimi kaldırılmıştır. Tarayıcı aynı origin API sözleşmesini kullanmaya devam eder; CORS ve sağlayıcı erişim bilgilerinin tarayıcıya taşınmaması için ağ istekleri sunucudan yapılır. `vercel.json` yalnız `web/` statik çıktı dizinini yayınlar, sağlayıcı katalogları sunucu fonksiyonuna özel olarak eklenir. GET health: transport=direct-provider, runtime=serverless/standalone. Sunucusuz çalışmada toplu EGO tarife eşitlemesi kapalıdır; tek hat yenilemesi ve yerel kalıcı Node hizmetindeki toplu eşitleme korunur. İETT üçüncü taraf kaynağı, mevcut web şehir kapsamı ve kaynak izinleri değişmemiştir. Canlı sağlayıcı ve dağıtım testi ayrıca gerekir.
