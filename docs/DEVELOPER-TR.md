# Transit TR — Geliştirici el kitabı

**Kaynak:** `f315bb7c030df28d02d3bba704c4ae32b3b8349f` · **Android:** 2.3.0 (28) at reference revision / referans sürümde; 2.4.0 (29) current / güncel · **Belge tarihi:** 12 Aralık 2026

[English](DEVELOPER-EN.md) · [Kaynak kodu dizini](DEVELOPER-SOURCE-INDEX.md) · [Belgeler](DEVELOPER.md)

Bu belge kaynak ağacının teknik açıklamasıdır. Yayımlanan APK, main dalı, CI çıktısı ve cihazda çalıştığı doğrulanmış paket aynı şey değildir. Buradaki davranışlar belirtilen kaynak sürümüne aittir. Sağlayıcı erişimi, lisans durumu ve çalışma anındaki kullanılabilirlik ayrıca doğrulanır.

## 1. Sistem ve depo yapısı

| Dizin | Görev |
|---|---|
| `android-legacy/` | Java 6 uyumlu ortak Android kaynakları, API 8 manifesti, varlıklar, yerel TLS kitaplığı |
| `android-modern/` | API 23+ bildirim, iş zamanlama ve aktif yolculuk servisi ekleri |
| `android-wear/`, `android-tv/` | Ayrı uygulama kimlikleri, manifestler ve platform giriş noktaları |
| `android-tests/` | Android cihaz/emülatör test uygulaması |
| `android-maplibre-lab/` | Ayrı deneysel Gradle projesi; ana APK'nın harita motoru değildir |
| `web/` | HTML, CSS, JS, Canvas harita, PWA, service worker |
| `web-service/` | Node.js HTTP sunucusu, sağlayıcı bağdaştırıcıları, rota/katalog API'si |
| `api/v2/[route].js` | Vercel üzerinde arka hizmete sunucu tarafı aktarım |
| `backend/` | Go tabanlı v1 HTTP hizmeti, Ankara ve yakın yer sorguları |
| `browser-worker/` | Playwright tabanlı ayrı EGO araştırma/erişim işçisi |
| `ios/` | Swift/UIKit uygulaması, yerel SQLite kataloğu ve widget hedefleri |
| `windows/` | C# WinForms/.NET Framework 4.8 uygulaması |
| `tools/`, `data/` | Veri dönüştürme, doğrulama, derleme, kaynak katalogları ve manifestler |
| `tests/`, `.github/workflows/` | Birim, sözleşme ve CI testleri |
| `legal/` | Kaynak izinleri ve genel yayın incelemesinin kanıt kaydı |

Android ve diğer istemciler ortak ulaşım kavramlarını paylaşır ancak birbirlerinin çalışma zamanı değildir. Android'deki OCR, kişiselleştirme, ücret ve arka plan navigasyonunun web/iOS/Windows'a otomatik taşındığı varsayılmamalıdır. Ana Android kodunda Google Play Services ve ayrı AI çalışma zamanı yoktur.

### Çalışma akışı

```text
Kullanıcı -> TransitActivity / RouteJourneyScreen
             | -> TrackingClient -> şehir sağlayıcısı -> Snapshot / Vehicle
             | -> CatalogStore / StreamCatalog / CityCatalogOTA -> Network
             | -> JourneyPlanner -> Plan -> Leg -> duraklar
             | -> OsmMapView / WalkGuide -> harita ve ilerleme
             | -> bildirim / yerel ayarlar / öğrenme ortalamaları
Web/iOS/Windows -> kendi istemcileri -> uygun HTTP API / yerel katalog
```

Ağ ve disk işi mümkün olduğunca işçi thread'inde yapılır; Android View güncellemeleri ana thread'e gönderilir. UI değişirken eski sorguların sonuçlarını kabul etmemek için nesil/sorgu sayaçları, yaşam döngüsü ve şehir/rota kontrolleri kullanılır. Bir sağlayıcı isteği tamamlanmış olsa bile ekranda gösterilmesi için bağlam hâlâ geçerli olmalıdır.

## 2. Android derleme ve araç zinciri

| Paket | minSdk | Kaynak | Uygulama kimliği |
|---|---:|---|---|
| legacy | 8 | ortak Java | org.transittr |
| modern | 23 | ortak + modern | org.transittr |
| android12plus | 31 | ortak + modern, ayrı metadata | org.transittr |
| wear | 23 | ortak + modern + wear | org.transittr.wear |
| tv | TV manifesti | ortak + modern + tv | TV manifestinden kontrol et |

Telefonların üç paketi aynı kimliği kullanır. `tools/build_android.py` manifesti varyanta göre dönüştürür; modern telefon targetSdk 28, legacy targetSdk 8'dir. Play Store'un güncel hedef API şartlarına uyum bu derlemeden çıkarılamaz. Wear/TV manifestleri ayrı okunur. Kaynak derleme ECJ ile Java 1.6 modundadır; lambda, Java 8 API'leri, AndroidX bağımlılığı eklemek ortak kaynak derlemesini bozabilir. Modern API'lere yapılan ortak kaynak çağrılarında sürüm denetimi ve gerektiğinde reflection kullanılır.

Gerekli araçlar: Python 3, JDK 17 (CI), ECJ 3.33.0, Android API 8 android.jar, API 34 android.jar ve build-tools 35.0.0 (mevcut imza iş akışı). Eski [TOOLCHAIN.md](TOOLCHAIN.md) önceki derlemelerin girdilerini içerir; sürüm geçmişini güncel CI ile karıştırmayın. Depo kökünden:

```sh
# Örnek yerel test anahtarı; yayın anahtarı DEĞİLDİR.
keytool -genkeypair -keystore /tmp/transit-test.jks -storepass android \
  -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 \
  -validity 30 -dname "CN=Transit TR local test"
export ANDROID_JAR=/path/to/android-8/android.jar
export ANDROID_MODERN_JAR=/path/to/android-34/android.jar
export ECJ_JAR=/path/to/ecj-3.33.0.jar
export BUILD_TOOLS=/path/to/build-tools/35.0.0
export KEYSTORE=/tmp/transit-test.jks KEY_ALIAS=androiddebugkey KS_PASS=android
ANDROID_VARIANT=modern python3 tools/build_android.py
```

Varyantı `legacy`, `android12plus`, `wear` veya `tv` olarak değiştirerek ilgili hedefi derleyin. Script ortak kaynakları ECJ ile derler, modern/özel kaynakları ekler, program.jar oluşturur, R8 ile DEX üretir, kaynakları aapt ile paketler, zipalign uygular, apksigner ile imzalar ve doğrular. Geçici çalışma dizini `build/android-*`, çıktı `dist/` altındadır. `ANDROID_TESTS=1` test uygulamasını derler. `tools/android-r8.pro` reflection ve manifest giriş noktalarının korunmasında önemlidir; isim değişikliği veya yeni servis ekledikten sonra R8 çıktısını ve manifesti doğrulayın.

```sh
"$BUILD_TOOLS/aapt" dump badging dist/transit-tr-v2.4.0-modern.apk
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs dist/transit-tr-v2.4.0-modern.apk
adb install -r dist/transit-tr-v2.4.0-modern.apk
adb shell dumpsys package org.transittr
adb logcat -d -s AndroidRuntime
adb shell dumpsys meminfo org.transittr
```

Kurulu paket farklı sertifikadaysa test anahtarıyla üzerine kurulum yapılamaz. Uygulamayı kaldırmak veriyi silebilir; önce desteklenen yedekleri alın. Sürüm kodu değiştirilmeden oluşturulan APK yeni OTA sürümü değildir. APK boyutu ve PSS gerçek çıktıda ölçülür; kaynak incelemesi RAM garantisi değildir.

## 3. İmzalama, yayın ve veri güncelleme

Özel `BasicOS2025/transit-tr-signing` deposundaki `android-signing.yml` incelenmiş tam kaynak SHA'sını sabitler ve main atasını kontrol eder. Dört varyant önce geçici test anahtarıyla derlenir. Sonraki ayrı sign işi adayın paket adı, minSdk, versionName ve versionCode değerlerini kontrol eder, mevcut kalıcı anahtarla yeniden imzalar, sertifika SHA-256 ve tek imzalayanı doğrular. Yayın anahtarı build işine verilmez. İmza malzemesi secret olarak tutulur; değerleri belgeye, loga, issue'ya veya genel depoya yazılmaz. İmzalı artefakt üretimi GitHub Release oluşturmaz. Mağaza için OTA'sız APK/AAB akışı ayrı iş akışıdır; eski pin veya sürüm doğrulaması nedeniyle otomatik güncel sayılmaz.

Public dağıtım için `legal/public-release.json` kanıt durumu ve `tools/legal_release_check.py` incelenmelidir. `TRANSIT_DISTRIBUTION=public` ile script yayın kontrolünü uygular. Bekleyen bir kayıt hukuka aykırılık kararı değildir; gerekli dağıtım kanıtı henüz kayıtlı değildir.

`ReleaseUpdater` telefonlarda GitHub Releases sürüm/varlık listesini inceler, SDK'ya uygun APK seçer; boyut, SHA-256, paket kimliği ve imzayı kontrol eder. HTTPS indirmeleri izin verilen GitHub varlık alanlarıyla sınırlıdır. En fazla 32 MiB APK ve 768 KiB liste yanıtı. Son dosya özel `files/ota/verified.apk`, geçici dosya `download.part` olur. Kurulum sistem paket yükleyicisi üzerinden kullanıcı onaylıdır. OTA'sız mağaza çıktısı ayrı hazırlanır. Katalog/veri güncellemesi APK güncellemesinden bağımsızdır; kullanıcı verisini güncelleme gerekçesiyle sıfırlamayın.

## 4. Veri modeli, şehir ve kaynaklar

`JourneyData` bütün Android bağdaştırıcılarının kullandığı normalleştirilmiş sözleşmedir:
- Vehicle: id, line, routeCode, direction, arrivalStop, etaSeconds, etaIsStopArrival, observedAt (Unix ms), signalAgeSeconds, estimated, passed; lat/lon derece, bilinmeyen sayılarda NaN veya -1. Plate/filo/model alanları yalnız kaynak sağlıyorsa doldurulur.
- Snapshot: rows (durak varışları), mapRows (ayrı filo konumları olabilir), busStops, separateMapRows, sourceAgeSeconds, receivedAt, suggestedRefreshMillis, stopServed ve kaynak/uyarı metni. mapVehicles() ayrı liste varsa onu kullanır. receivedAt kaynak GPS zamanı değildir.
- Station: code (string, baştaki sıfırlar korunur), name, lat/lon, elevatorCount ve accessibilitySource.
- Route: sıralı stops, geometri parts, schematic, stale, at, source, code/name. Şematik bağlantı gerçek yol geometrisi değildir.
- RailLine: city, id, name, color, stations. Saat modeli GPS değildir.

`CityRegistry` şehir kimliği, merkez koordinatı ve sağlayıcıyı tutar. Ankara 0, İstanbul 1, İzmir 2, Kocaeli 3, Konya 6, Aydın 7, Antalya 8, Bursa 9, Kayseri 10. ASİS için çoğunlukla 1000+ işletme kodu; ek Kentkart şehirleri 2001–2019. Kimlikler favori/katalog/ayar anahtarlarını etkiler, yeniden numaralandırılmamalıdır. Seçicide görünmek, canlı servisin mevcut veya lisanslı olduğu anlamına gelmez. Bazı eski kayıtlar yalnız uyumluluk için korunur. `CityRegistry.valid` ile denetle; bilinmeyen get çağrısı Ankara'ya düşebilir.

| Sağlayıcı | Android giriş noktası | Ayrım |
|---|---|---|
| EGO | EgoMobile, EgoRealtime, TrackingClient | Mobil GPS ve ayrı durak ETA sorgusu; hata durumunda eldeki kaynak sonuçları |
| İETT | IettClient | Hat, durak ve yön |
| İzmir | EshotClient | Dakika servisi; hata durumunda açık servis bilgisi, dakika uydurulmaz |
| Konya | KonyaClient | ATUS verisi, varsa tarife |
| Kentkart | KentClient | Şehir bazında sözleşme |
| ASİS | AsisCityClient, AsisAuth | İşletme bazlı erişim, kullanılabilirlik ayrı |
| Bursa | BursaClient | Durak ve filo kapsamı ayrı |
| GTFS-RT | GtfsRealtime | Yapılandırılmış gerçek feed varsa, Kayseri dahil deneysel destek |

`TrackingClient.query(city,stop,line,direction)` durak için 1–8 rakamı, hat için en fazla 16 izinli karakteri kontrol eder. Her adapter ham JSON/XML/HTML'yi normalleştirir; servis şeması değişirse açık hata/eksik veri döndürmelidir. Kullanıcıya özel sırlar ve erişim anahtarlarını koda veya yeni belgelere kopyalamayın. TLS alan adı ve sertifika doğrulaması kapatılmamalıdır; `MapHttp`, `ApiHttp`, `LegacyTls`, `TlsSecurity` ve paketlenmiş TLS bileşenine bakın. 401/403/429/503, zaman aşımı, bozuk veri, eksik yön ve tarih alanları ayrı test edilmelidir.

## 5. Canlılık, araç kimliği ve takip

`JourneyWarnings.freshArrival`: tahmini olmayan, geçmemiş, seçilen durağa özel ETA, eşleşen hat/yön, 0–86399 saniye aralığında varış ve en çok 180 saniye yaş. Kaynak yaşının bilinmemesi sıfır kabul edilmez; araç sinyal yaşı veya kaynak zamanından doğrulama gerekir. Aynı aracı duraklar arasında eşlemek için `stableVehicleId` bilinen sağlayıcı ön eki ve geçerli kalıcı kimlik ister; tablo satır numarası kalıcı araç kimliği değildir. LiveTrackingAssistant kalan süreyi kaynak yaşı ve alınan zamanla ilişkilendirir; eskimiş ETA'yı canlı olarak tutmaz.

`BusBunching` aynı durak, hat ve yönde farklı araçların birbirine yakın doğrulanmış varışlarını değerlendirir. Bu, yolcu yoğunluğu veya gerçek araçlar arası yol mesafesi değildir. `LineReliability` en az 60 sn aralıklı, en çok 5 dk aralıklı taze aynı araç tahminlerinin hedef varış zamanını karşılaştırır; 120 sn tolerans, en az 5 karşılaştırma; bellekte sınırlı ve 24 saatte eskir. Ölçülen ETA tutarlılığıdır, işletmeci zamanında kalkış oranı değildir. Durak ekranı doğrulanmış yaklaşan araç sayısını gösterebilir; kişi sayısı değildir.

`TrackingInterval` kaynak önerisini, kullanıcı ayarını ve hata geri çekilmesini birleştirir. `BatteryThrottle` şarj edilmeyen pil %15 veya altındayken periyodu en az 60 saniyeye çıkarır. Arka planda sürekli filo taraması yapıldığı sonucuna varılmamalıdır.

## 6. Katalog, raylı sistem, harita ve trafik

Bundled kataloglar çevrimdışı durak/hat araması, sıralı durak ve rota ağını besler. CatalogStore yerel erişim, StreamCatalog ağ yükleme, RouteRepository geometri önbelleği, StopResolver durak eşlemesi, ScheduleCache/EgoSchedule yerel tarife sorumluluklarını taşır. `tools/import_gtfs.py`, `build_catalog.py`, `build_stream_catalog.py`, `build_route_data.py`, `build_rail.py`, `compact_android_data.py`, `export_web_data.py` veri üretimini destekler. Her veri değişikliğinde yön, sıra, koordinat, kimlik, tarih ve lisans kontrol edilir.

`CityCatalogOTA` seçilen şehir için GitHub'daki katalog paketini indirir, 1 MiB sıkıştırılmış / 4 MiB açılmış sınırlarını, kimlik ve içerik doğrulamasını uygular. Özel dosya `catalog-ota-<city>.gz`; başarısızlıkta yerel veri korunur. `OsmMapView` yerel Canvas ile OSM karoları, araç noktaları, durak ve güzergâh çizer. Karo yokken katalog kullanılabilir; harita görüntüsü çevrimdışı garanti değildir. `StorageBudget` yönettiği cache için 131072 bayt (4 KiB blok hesabı) hedefler; tüm uygulama verileri, geçici fotoğraf veya APK bu sınır değildir.

`MetroData` paketlenmiş raylı ağları, `RailEstimator` saat/süre modelini kullanır. Tarife, sinyal kaybı veya hat geometrisi gerçek tren konumu oluşturmaz. İstasyon çıkışları ve asansör alanları OSM/yerel veriden gelebilir; geçici arıza doğrulaması değildir.

Trafik katmanları:
1. BusMotion yalnız alınmış araç konumlarını eşler: 256 araç, 180 sn eskime, 10–120 sn örnek farkı, 60–2500 m hareket, 5–100 km/s, bilinen durağın 50 m yakını hariç. Aynı yön/segmentte en az iki uygun örnek ile sınırlı maliyet düzeltmesi; yol trafiği ölçümü değildir.
2. TrafficFeed isteğe bağlı yetkili HTTPS uç noktası. `GET ?city=0` sözleşmesi:
```json
{"city":0,"observedAt":1797076800000,"source":"authorized-example","segments":[{"lat1":39.9,"lon1":32.8,"lat2":39.91,"lon2":32.81,"durationFactor":1.6,"line":"481_G","fromStop":"12345","toStop":"12346"}]}
```
Örnek sentetiktir. Gözlem zamanı ms; en fazla 3 dk yaş, 2000 segment, faktör 1–8, segment <=5 km. Hat ve durak sırası eşleşmeden rota maliyetine uygulanmaz; raylı sistem hariç.
3. HistoricalTraffic 24 saat × 7 gün dakika/10 km CSV profili; geleceğe dönük tahmin, canlı değil.
4. WeeklyTraffic Ankara için izinli ve özetlenmiş haftalık hız hücrelerini doğrular. 06–12, 12–18, 18–24 Türkiye saati; 00–06 ölçüm yok. En çok 4096 yönlü hücre, yaklaşık 0.0025 derece ızgara. Sadece geçerli tarih ve hash ile kullanılır; SHA-256 tek başına bağımsız yayıncı imzası değildir. [Araştırma akışı](ANKARA-WEEKLY-TRAFFIC.md) izin, örnekleme, toplulaştırma ve dağıtım kapılarını açıklar. Test başarısı gerçek tam filo ölçümünün yapıldığı anlamına gelmez.

## 7. Rota arama algoritması

`JourneyPlanner.Network` 30.000 durak, 4.000 hat, 200.000 kenar sınırı taşır. Line.ids yön sıralı durak dizisidir. Network.rails raylı hatları iki yönlü ekler. Koordinat kabulü Türkiye için 35–43 enlem, 25–45 boylam aralığıdır. distance yerel yaklaşık düzlem hesabı (metre); yol mesafesi değildir.

`find` başlangıca yakın durakları yürüyüş etiketiyle başlatır, hatları tarayıp bekleme ve seyahat maliyetlerini toplar, son durağa yürüme ile hedef maliyetini karşılaştırır. Izgara hücreleri üzerinden yakın durak aktarması araştırılır. Daha önce bulunan maliyetten kesin iyileşme olmayan etiketler elenir; pozitif döngüler büyümez. Sabit aktarma sayısı limiti yoktur, ancak erişim/aktarma mesafe ve ağ limitleri vardır. Varsayılan erişim 1000 m, aktarma 300 m, yürüyüş 1.2 m/sn, aktarma payı 60 sn. Raylı model yaklaşık 8 m/sn, otobüs 4 m/sn + her segment 20 sn. `Costs.wait/ride` sağlayıcı veya tahmin maliyetini ayırır. Çıktı en çok üç iyileşen seçenek; tüm olası rotaların Pareto optimizasyonu değildir.

Plan.seconds, walkMeters, rideMeters, walkSeconds, waitSeconds, rideSeconds, transferSeconds, transfers ve Leg listesi toplamları içerir. Bacaklarda code, rail, duraklar, süre ve mesafe bulunur. Zaman alanları saniye, duvar saati ms, SystemClock.elapsedRealtime süre ölçümü içindir. Güncel yolculukta canlı biniş doğrulaması başarısız olan seçenekler elenebilir; gelecekteki plan için bu durum canlı sefer garantisi değildir.

Tercihler bulunan seçenekler üzerinde hızlı, az aktarma, kısa yürüyüş, konfor, hava, az efor, az bekleme, istasyon erişim kaydı ve ücret sıralaması yapar. En ucuz küresel rota araması değildir. `ArrivalPlan` bugün–7 gün sonrası hedef varış ve 10 dk pay ile çıkış hesabı; `DepartureReminder` yerel yaklaşık alarm. Saatlik/haftalık trafik geleceğe yönelik model sağlar.

## 8. Aktif navigasyon yaşam döngüsü

`RouteJourneyScreen` durumları: hedef seçme → plan → binişe yürüme → durakta bekleme → biniş onayı → araçta → aktarma veya son yürüyüş → tamamlanma. Her bacak kendi board/destination/current/step değerlerine sahiptir. GPS hassasiyet, güncellik ve yakınlık eşiğiyle durak geçişi doğrulanır; elle ilerleme ve izinli metro tarife ilerlemesi ayrıdır. İki/ bir durak kala ve inişte ses/titreşim/bildirim uyarısı; GPS olmayan tünelde zaman modeli tahminidir.

Binişte stableVehicleId doğrulanırsa aynı otobüsün iniş durağı ETA'sı sorgulanabilir; farklı/kimliği belirsiz araçta model kullanılır. Son sefer ve aktarma riski yerel tarifeye dayalıdır. Alternatif rota otomatiği güncel biniş kanıtı, süre kazanımı, yürüyüş ulaşılabilirliği, nesil ve durum kontrolleri gerektirir. Araçtayken otomatik başka hatta geçiş yoktur. RouteDeviation ardışık hareketli doğru GPS ölçümlerini durak geometrisiyle kıyaslar: doğruluk <=35 m, hız 2–45 m/sn, örnekler >=5 sn, 3 sapma/ters yön kanıtı, 180 sn uyarı aralığı. Yanlış araç kimliğini kesin belirlemez.

`PedestrianClient` kullanıcı onayıyla yaya güzergâhı, geçiş/kaldırım ve yükseklik kayıtlarını kullanır. Koordinatlar ilgili harita/yürüyüş servislerine gider; çevrimdışı düz çizgi fallback'i gerçek yol değildir. WalkGuide geometriye projeksiyon, kalan mesafe ve dönüş talimatı üretir. Yeni otomatik sorgu en az 60 sn aralıklı; 5 km sınırı; 70 m sapma ve uygun GPS ile yeniden sorgu. Konfor veya erişilebilirlik kayıtları güvenlik garantisi değildir.

`JourneyForeground` API 23+ telefonlarda isteğe bağlı aktif yolculuk servisi. Derleme telefon manifestine foreground service ve location izinlerini ekler. Ekran kapalıyken aynı süreçteki controller'ın GPS/ETA döngülerini sürdürmesine yardım eder; kullanıcı uygulamayı sonlandırırsa süreçten yolculuk geri yüklenmez. START_NOT_STICKY, bildirim ID 17306. Normal yaklaşma/iniş bildirimi 17303. ModernApproach API 24+ geri sayım, API 26+ süre dolumu. Ekran gizliyken dialog ve otomatik rota değişikliği sınırlandırılır. Android izinleri, pil kısıtı ve cihaz üreticisinin süreç yönetimi fiziksel test gerektirir.

## 9. Öğrenen navigasyon

`NavigationLearningModel` saf Java hesapları, `NavigationLearning` özel SharedPreferences `navigation-learning-v1`, `RouteJourneyScreen` ölçüm ve yaşam döngüsü. Varsayılan enabled=false. Üçlü kapı: enabled && visible && navigating; yalnız aktif yürüyüş/bekleme/araçta ve navigasyon ekranı görünürken. Ekran kilidi/pause, stop ve close ölçüm zincirini keser. Önceden öğrenilmiş değerler ayar açıkken planlamada kullanılabilir; kapalıyken manuel/varsayılan değerler kullanılır. Reset aynı enabled değerini koruyup ölçümleri siler. Sık rota veya konum geçmişi kaydı yapılmaz.

- Yürüme: gerçek routed geometri, off <=25 m, doğruluk <=20 m, GPS hız 0.5–2.2 m/sn, geometrik ilerleme hızı 0.4–2.4, fark <=0.65. 10–30 sn örnek aralığı. Birleşik ölçüm 0.6–1.8 m/sn ile sınırlanır.
- Aktarma: GPS/elle doğrulanan sonraki biniş durağına varışa kadar süre, mesafe ve hızdan ek pay; 60–300 sn. Başlangıç/sonuç/ekran gizlenmesi geçersiz ölçümü keser.
- Hat süresi: tamamlanan bacağın geçen süresi ile varsayılan sürüş modeli oranı. 90–14400 sn, kabul oranı 0.5–3, kullanılan gecikme çarpanı 1–1.5. Tarife ilerlemesi/rota sapması ölçümü iptal eder.
- En az beş geçerli örnekten sonra tahmin kullanılır. Ortalama güncellemesi sınırlı 40 örnek ağırlığı, 64 hat kaydı; eski kayıtlar atılır. Veri: ortalama, sayım, hat/şehir kodu, son kayıt zamanı; koordinat izi yok.
- Planner overload'unda kişisel walkMps ve transferBufferSeconds, learned Costs ile hat maliyeti kullanılır. Canlı sağlayıcı ETA'sını uydurmaz. Bu, tüm alternatif veya tüm platformlarda kişiselleştirme olduğu anlamına gelmez.

## 10. Ücret ve abonman hesapları

FareSettings şehir bazında `journey-experience` içinde kuruş cinsinden genel aktarma, öğrenci aktarma, öğrenci, tam, tam aktarma saklar; öğrenci modu, süre penceresi ve maksimum aktarma sayısı ayrı. Bilinmeyen -1; genel aktarma yedek değer olabilir. Ankara kod varsayılanları 23.08.2026 tarifesi olarak 20/12 öğrenci, 40/20 tam (TL); güncel ücret kaynağı ayrıca kontrol edilmeli. FareEstimate.charges bacak bazlı yürüyüş + transfer payı + bekleme + önceki sürüşü değerlendirir; ilk biniş ve pencere/sayı aşımı tam seçili temel tarifeye döner. Ankara ilk aktarmasında kod içi EGO ring listesi ile M1–M4/Ankaray iki yönlü ücretsiz kuralı uygulanır. Diğer hat/özel tarifeler ve mesafeye bağlı ücretler doğrulanmış değildir; resmi liste değişikliklerini test edin. Ücretler tahmini, gerçek kart harcaması değil. PassBudget kullanıcının elle girdiği toplam/kalan hak ve bedel üzerinden senaryo; kart bakiyesi okumaz. Aylık özet kaydı ayrı opt-in; toplam, süre, mesafe ve tahmini ücret.

## 11. Kamera ve OCR

TransitActivity.openStopCamera sistem kamera intent'i, geçici content URI ve okuma/yazma izinleriyle tam fotoğraf alır. ShareProvider yalnız izinli dosya adlarına erişir; kamera sadece stop-camera.jpg yazabilir. stopImage önce görüntü boyutlarını okur, uzun kenarı örnekleme ile yaklaşık 1200 px'e düşürür, RGB_565, EXIF rotasyonu; küçük thumbnail yalnız fallback. İşçi thread'inde OCR, ardından ana thread'de kullanıcı doğrulaması. Başarılı okuma doğrudan otomatik sorgu değildir; kullanıcı canlı takibi seçer. Dosya işlem sonunda silinir; iptal ve çökme senaryolarında temizliği ayrıca test edin.

`StopNumberOcr`: gri ton (ağırlıklı RGB), Otsu eşiği, iki polarite, 8-komşuluk bağlı bileşen, boyut/şekil filtreleri, 5×7 şablon, satır/hiza/aralık denetimi, hata ve ikinci aday farkı. Kamera en fazla 480×480 bölgeye örnekler, çakışan kırpmalar arasında oy karşılaştırır. Ankara 5 hane; diğer şehirlerde 1–6 olası hane, eşik ve bağlam sınırlamaları vardır.
`RedStopDigits`: aynı Java dosyasındaki ek kırmızı baskı tanıyıcı. Normalize renk farkı 255*(R-G)/max(1,R+G), integral görüntü ile yerel ortalama, üç pencere yarıçapı, bağlı bileşenler, 12×16 bit şablon, dört baskı şekli ailesi, Hamming farkı ve en yakın iki rakam arasında güven payı. Satır adayları birleştirilir; uzun sayı kesilmez, en az iki yerel eşik oyu ve kırpma uyuşmazlığında null. EGO tipi kırmızı tabela için ek yol; genel OCR veya tüm yazı tiplerinde başarı garantisi değildir. Sentetik fixture'lar gerçek fotoğraf başarısını kanıtlamaz. Test: eğik, gölgeli, parlak, uzaktan, çok satırlı, yanlış şehir, büyük JPEG, iptal, EXIF ve düşük bellek.

## 12. Yerel kayıtlar, güvenlik ve hata ayıklama

Favorites/RecentQueries/QueryBackup seçili sorguları, WidgetFavorites widget sorgularını, yerel rutinler hedefleri saklar. Öğrenme, aylık istatistik, rutin ve canlı takip ayrı mekanizmalardır. Yedekleme kapsamına girmeyen özel ayarların korunduğunu varsaymayın. `LocalStopReports` yerel kısa süreli notları tutar, resmi kapanış veya ortak kullanıcı bildirimi değildir. `LocalVehicleObservation`, CrowdingEstimate, VehicleModelCatalog kaynaklı bilgi/yerel gözlem ile bilinmeyeni ayırır. Doluluk, klima, erişilebilirlik veya model bilgisi doğrulanmamışsa boş/bilinmiyor olmalıdır.

Kaynak hata ayıklamada önce şehir/hat/yön/durak, kaynak zamanı, alınma zamanı, ETA türü ve katalog sürümü karşılaştırılır. 0, -1 ve NaN farklı anlamdadır. Ham sağlayıcı cevapları, cihaz konumu, erişim tokenı veya anahtar loglanmamalıdır. Debug için temiz sentetik fixture, HTTP durum, boyut, zaman ve sayım yeterlidir. Gizlilik metinleri `web/privacy.txt`, `docs/PRIVACY-TR.md`, kullanım `web/terms.txt`, lisans `LICENSE` (Apache-2.0 kod), `THIRD-PARTY-NOTICES.md`; dış veriler otomatik olarak Apache lisansına geçmez.

## 13. Web / PWA / HTTP servisleri

`web-service` Node.js 22+; `node web-service/server.mjs` veya `npm run web:start`. Varsayılan 127.0.0.1:8080; PORT/HOST yapılandırılabilir. PWA/konum uzaktaki istemcide HTTPS ister. Web uygulaması shell, service worker, katalog ve canlı katmanı ayırır. `offline-bootstrap.js` seçili şehir paketi için manifest, URL origin, boyut ve SHA-256 denetimi yapar; doğrulanmış offline katalog CacheStorage sınırı 1 MiB, diğer cache'ler ayrı. Paket büyükse kesilmez. Harita karolarının toplu offline indirmesi yoktur.

| API v2 | Parametre |
|---|---|
| cities, health | — |
| live | city, stop, line?, direction? |
| route | city, line, direction?, variant? |
| catalog | city, kind=routes/stops, q, offset |
| nearby | city, lat, lon |
| rail | city, line |
| schedule | line, refresh? |
| stop-times | city, stop (tarife) |
| sync | GET durum; POST başlat/ cancel=1 |
| statuses | duyurular |
| offline, offline-manifest | city |

```sh
curl -f 'http://127.0.0.1:8080/api/v2/health'
curl -f 'http://127.0.0.1:8080/api/v2/catalog?city=0&kind=stops&q=Kizilay&offset=0'
```

Vercel `api/v2/[route].js` yalnız GET/POST ve sınırlı route ismi kabul eder; sorguyu belirlenmiş upstream'e iletir, seçili yanıt başlıklarını döndürür. Sunucu tarafı `VERCEL_AUTOMATION_BYPASS_SECRET` eksikse 404; erişim hatasında 502. Bu secret istemciye konmaz. Go `backend/` ayrı v1 servisidir; örnek `/api/v1/nearby`, koordinat doğrulaması, Overpass 1200 m sorgu, 10 dk bellek cache ve eşzamanlı istek kapısı. `cd backend && go test ./...` ile test. Browser-worker ayrı Playwright bileşenidir; yalnız izinli kaynaklarla çalıştırılır, Android'e gömülü değildir.

## 14. Diğer istemciler

- iOS: [ios/README.md](../ios/README.md), Swift/UIKit, iOS 11+ hedef, yerel SQLite, Xcode 14.3.1 tarihsel araç zinciri, Python. `ios/build_ipa.sh --unsigned output.ipa` imzasız IPA; gerçek cihaz için geçerli Apple imzası/provisioning gerekir. TodayWidget iOS 11–13 ve WidgetKit iOS 14+, App Group eşleşmesi. TRANSIT_API_URL yapılandırması; Android öğrenme/OCR özellikleri ayrı geliştirilir.
- Windows: [windows/README.md](../windows/README.md), .NET Framework 4.8/WinForms, Win7 SP1+ hedef; `python windows/build_catalog.py windows/data`, `dotnet build windows/TransitTR.Windows.csproj -c Release`, çıktı bin/Release/net48, NSIS kurulum. TLS ve gerçek Win7 ayrı test.
- Wear: `WearActivity`, ortak kaynak, watch manifest; telefonla aynı paket kimliği değildir. Fiziksel saat testi ayrı.
- TV: `TvActivity`, `TvBoard`, `TvDream`, `TvSettingsActivity`, TV manifesti. Uzaktan kumanda odağı ve ekran koruyucu testleri.
- MapLibre lab: bağımsız deney; ana yerel Canvas motoru ile aynı APK değildir.

## 15. Test ve bakım kılavuzu

`.github/workflows/android-build.yml` saf Java ve kaynak güvenlik testleri; yeşil sonuç imzalı APK, canlı servis veya gerçek telefon garantisi değildir. İmza deposu ayrıca ECJ/R8/aapt/apksigner çalıştırır. Kaynak testleri için örnek:

```sh
mkdir -p /tmp/transit-test
javac -d /tmp/transit-test android-legacy/src/org/transittr/StopNumberOcr.java tests/java/StopNumberOcrTest.java
java -cp /tmp/transit-test org.transittr.StopNumberOcrTest
javac -d /tmp/transit-test android-legacy/src/org/transittr/JourneyData.java android-legacy/src/org/transittr/JourneyPlanner.java android-legacy/src/org/transittr/NavigationLearningModel.java tests/java/NavigationLearningModelTest.java
java -cp /tmp/transit-test org.transittr.NavigationLearningModelTest
npm ci
npm test
npm run test:web
npm run test:service
python3 tests/weekly_traffic_test.py
```

CI'daki gerçek javac kaynak listesi bağımlılıkların otoritesidir; yeni sınıf eklenirse her iki test iş akışını kontrol edin. Python veri testleri için mevcut fixture/veri paketleri gerekir. Android cihaz testleri `android-tests` altındadır; ilgili çalıştırma komutunu önce test manifestiyle eşleştirin. Test matrisinde minSdk 8, 23, 31 ve güncel Android, Wear/TV ayrı; izin yok, uçak modu, stale ETA, hat/yön değişimi, çok aktarma, uygulama arka plan, süreç öldürülmesi, düşük RAM, güncelleme/sertifika, iptal ve bozuk cevap. PSS, APK bytes, CPU ve ağ istek sayısı ayrı ölçülmeli.

Yeni sağlayıcı/şehir için: izin ve lisans → sabit şehir kimliği → adapter normalizasyonu → katalog üretimi → route direction ve gerçek kaynak zamanı → fixture testleri → kontrollü canlı sorgu → cihaz testi → belge ve yayın incelemesi. Yalnız şehir seçicide kayıt açmak yeterli değildir. Yeni özelliklerde önce test edilebilir saf model, sonra platform UI ve yaşam döngüsü entegrasyonu; değişen veri sözleşmesini ve kullanım sınırlarını burada güncelleyin.

### Bu kaynak sürümünde açık doğrulama alanları

Gerçek kırmızı tabela OCR başarısı; farklı üreticilerde ekran kapalı navigasyon; aktarma/hat öğrenme ölçüm doğruluğu; bütün şehirlerin anlık servis kapsamı; Ankara tam filo/haftalık trafik gerçek veri ve dağıtım izinleri; güncel tarife/özel hatlar; güncel mağaza hedef API/dağıtım uyumu; non-Android özellik eşitliği; fiziksel cihaz performansı. Bunlar belgede uygulanan kod ile test sonucu arasındaki ayrımı korumak için belirtilmiştir.

[Kaynak dosyaları](DEVELOPER-SOURCE-INDEX.md) · [Mevcut teknik durum geçmişi](V2.2.0-ENGINEERING-STATUS.md) · [Kaynak ve lisanslar](../THIRD-PARTY-NOTICES.md) · [Güvenlik](../SECURITY.md)


[Bütün şehirlerin API yolları ve işletme kimlikleri](CITY-API-TR.md)
