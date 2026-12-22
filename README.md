<p align="center">
  <img src="docs/logo.webp" alt="Transit TR logo" width="128" height="128">
</p>

<h1 align="center">Transit TR</h1>

**Developer documentation / Geliştirici belgeleri:** [Index](docs/DEVELOPER.md) · [Türkçe](docs/DEVELOPER-TR.md) · [English](docs/DEVELOPER-EN.md) · [Source index](docs/DEVELOPER-SOURCE-INDEX.md) · [Şehir API'leri (TR)](docs/CITY-API-TR.md) · [City APIs (EN)](docs/CITY-API-EN.md) · [GitHub Pages](docs/GITHUB-PAGES.md)

**[Web / PWA — GitHub Pages](https://basicos2025.github.io/transit-tr/)** · [Dağıtım / deployment](https://github.com/BasicOS2025/transit-tr/actions/workflows/github-pages.yml)

Android 2.2+, 6+ ve 12+ için yerel, hafif toplu taşıma ve navigasyon uygulaması. Web/PWA, iOS, Windows, Wear OS ve Android TV sürümleri de bulunur.
<p align="center">
  Son yayımlanan Android ve Wear OS sürümü: <a href="https://github.com/BasicOS2025/transit-tr/releases/tag/v2.4.0"><strong>v2.4.0</strong></a>
</p>
<p align="center">
  <a href="https://github.com/BasicOS2025/transit-tr/releases">
    <img src="https://img.shields.io/badge/APK-%C4%B0ndir-3DDC84?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="APK İndir">
  </a>
</p>
<p align="center">
  <a href="https://github.com/BasicOS2025/transit-tr/releases/">
    <img src="https://img.shields.io/github/v/release/BasicOS2025/transit-tr?label=Release" alt="Release">
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-Apache%202.0-blue" alt="License">
  </a>
  <a href="https://github.com/BasicOS2025/transit-tr/releases/tag/v2.4.0">
    <img src="https://img.shields.io/badge/Android-2.2%2B-3DDC84?logo=android" alt="Android">
  </a>
  <a href="https://basicos2025.github.io/transit-tr/">
    <img src="https://img.shields.io/badge/Web%20%2F%20PWA-GitHub%20Pages-blue?logo=github" alt="Web / GitHub Pages">
  </a>
</p>

<p align="center">
  <a href="https://github.com/BasicOS2025/transit-tr/stargazers">
    <img src="https://img.shields.io/github/stars/BasicOS2025/transit-tr?style=for-the-badge&logo=github&color=gold" alt="Stars" />
  </a>
  <a href="https://github.com/BasicOS2025/transit-tr/network/members">
    <img src="https://img.shields.io/github/forks/BasicOS2025/transit-tr?style=for-the-badge&logo=github&color=blue" alt="Forks" />
  </a>
</p>


## v2.4.0 — Güncel sürüm / Latest release

GitHub Pages Web/PWA: [v2.4.0 web uygulaması](https://basicos2025.github.io/transit-tr/). [12 Aralık 2026 dağıtımı](https://github.com/BasicOS2025/transit-tr/actions/runs/49023174846) başarılı. 39 şehir/işletme kaydı yayımlanan pakete dahil edildi; Kocaeli ve Antalya katalogları kısmi. Canlı sağlayıcı erişimi ve tüm tarayıcı işlevleri ayrıca doğrulanmalıdır. [Dağıtım ve kapsam](docs/GITHUB-PAGES.md).

**VersionName:** `2.4.0` · **VersionCode:** `29` · Android telefon ve Wear OS kaynakları.

- Çevrimdışı kırmızı tabela OCR, kişisel ücret ve abonman tahminleri.
- İsteğe bağlı gerçek yaya güzergâhı, ekran kapalı navigasyon ve kilit ekranı özeti.
- Araç birikme, ETA tutarlılığı ve olası güzergâh sapması uyarıları.
- İsteğe bağlı, yalnız açık aktif navigasyon ekranında yerel öğrenme.
- Türkçe ve İngilizce teknik geliştirici belgeleri.
- Android ulaşım sorguları yerel sağlayıcı bağdaştırıcılarıyla doğrudan kaynak servisine gider; sabit Vercel ulaşım API bağımlılığı yoktur. İETT durak/güzergâh üçüncü taraf kaynağı ayrıca belgelenmiştir. [API referansı](docs/CITY-API-TR.md).

**Android/Wear OS:** [v2.4.0 yayımlandı](https://github.com/BasicOS2025/transit-tr/releases/tag/v2.4.0). 12 Aralık 2026 (Türkiye saati) itibarıyla dört APK herkese açık olarak indirilebilir. [Sürüm notları ve indirmeler](https://github.com/BasicOS2025/transit-tr/releases/tag/v2.4.0). Özel imzalama testleri başarılıdır; yayımlanan dosyaların bu test çıktılarıyla birebir eşleşmesi ayrıca doğrulanmamıştır.

**Web/PWA v2.4.0:** Ana web adresi artık GitHub Pages. Canlı veri için varsayılan Vercel arka ucu son dağıtımda `git_info_fail` nedeniyle hazır değildir; doğrudan tarayıcı kaynaklarının kapsamı CORS ile sınırlıdır. Statik istemci, mevcut yerel katalog paketlerini kullanır; desteklenen canlı veri yollarına tarayıcıdan doğrudan bağlanmayı dener. Katalog ve arayüz GitHub Pages'te çalışır; canlı sorgular varsayılan Transit TR veri sunucusuna gider ve sunucu başarısızsa doğrudan erişilebilir kaynak denenir. Kimlik doğrulaması gerektiren servisler ve CORS engelli kaynaklar Pages modunda kullanılamayabilir. Ayrı Node.js servisi, tam sunucu tabanlı bağdaştırıcılar için kaynakta korunmuştur.

## v2.3.0 

**VersionName:** `2.3.0` · **VersionCode:** `28` · **Kaynak:** [GitHub main](https://github.com/BasicOS2025/transit-tr/tree/main)


### Yenilikler

- **Yolculuk Radarı:** Seçilen başlangıç ve hedef için doğrulanabilen canlı binişlerle alternatif rota fırsatı taraması; süre kazanımı yalnız yeterli karşılaştırma varsa önerilir.
- **Yetişebilir miyim?:** Kaynak varış süresi, GPS yürüyüş mesafesi ve isteğe bağlı yerel yürüyüş hızından ihtiyatlı yetişme değerlendirmesi.
- **Yağmurdan Kaçış ve Konfor Tahmini:** Hava modeli, yürüme uzunluğu, aktarma sayısı ve bekleme süresine göre rota tercihi; gerçek koltuk/doluluk garantisi verilmez.
- **Akıllı Çıkış Saati, Aktarma Koruması ve Son Sefer Koruması:** Yerel planlı sefer bilgisine dayalı uyarılar, gerçek seferin teyidi değildir.
- **Yolculuk Karnesi, Zaman Makinesi ve Kişisel Yürüyüş Hafızası:** Kullanıcının izniyle cihazda tutulan sınırlı yolculuk ölçümleri ve tarihsel/varsayımsal hesaplar.
- **Eski Sinyal Uyarısı, Akıllı Pusula, Tünel Modu ve Sessiz Navigasyon:** Güncelliğini yitirmiş araç sinyalleri, yön/bearing, metroda GPS'siz tahmin ve isteğe bağlı titreşimli yönlendirme.
- **Canlı Takip Asistanı:** Durağa özel güncel varış sıralaması, aynı hattın sonraki aracı, sınırlı araç hareket geçmişi, isteğe bağlı yaklaşma bildirimi, yakındaki alternatif duraklar ve açık harita durak konforu kayıtları.
- **Metrodan otobüse aktarma:** Ankara, İstanbul ve İzmir raylı sistem ekranında istasyon seçip 350 m kuş uçuşu içindeki kataloglu otobüs duraklarını ve hat numaralarını görebilirsin. Katalogda Ring olarak tanımlı hatlar önce gösterilir. Hat seçimi mevcut canlı varış sorgusunu açar; katalog eşleşmesi gerçek ring hizmeti, yaya yolu veya canlı ETA garantisi değildir.
- **Durak durum bildirimi:** Geçici kapanma veya erişim sorununu yolculuk menüsünden bu cihazda iki saat saklayabilirsin. Bildirim resmî kurumlara ya da diğer kullanıcılara gönderilmez ve doğrulanmış kapanış bilgisi değildir.
- **Son sefer ve veri tazeliği:** Mevcut tarife tabanlı son sefer uyarısı ile canlı/önbellek verisi yaşı gösterilir. Tarife, gerçek sefer iptali veya araç varışını kanıtlamaz.
- **Kayıtlı yolculuk ve yakın duraklar:** Ev/İş/Okul hedefleri cihazda saklanır; alternatif durak ve rota seçenekleri erişilebilir veri kapsamıyla sınırlıdır. Harita kayıtları engelsiz erişim veya güvenli yaya yolu garantisi değildir.
- **Kameradan durak numarası ve Konforlu Yürüyüş:** Fotoğraf çözünürlüğü/kırpma düzeltmeleri ve haritadaki yaya yolu/geçit kayıtlarına dayanan temkinli yürüyüş seçeneği. Gerçek dünya güvenliği veya bütün cihazlarda tanıma başarısı garanti edilmez.

### Android paketleri, imza ve OTA

Android 2.2+ (Legacy), 6+ (Modern), 12+ ve Wear OS paketleri [özel imzalama deposundaki 5 Aralık 2026 Actions çalışmasında](https://github.com/BasicOS2025/transit-tr-signing/actions/runs/47496420056) `71e705d` kaynak kodundan üretildi ve kalıcı imza sertifikasıyla doğrulandı. Sertifika SHA-256: `a19e82b641781d4a45d011a2b6661763f0d826c1699e0094aafb839370d97a19`. `release-signed` dosyaları özel depoda yetkili erişime açıktır; 

**Emülatör doğrulaması (5 Aralık 2026):** Android 6 (API 23) üzerinde Modern, Android 16 (API 36) üzerinde Android 12+ paketi kalıcı imzayla kuruldu ve uygulama açıldı. Android 16’da Eryaman 5 için yakın otobüs listesi doğrulandı: 542, 542-1 ve 545 hatları 138 m katalog mesafesiyle gösterildi. 542 seçildiğinde uygulama canlı varış ekranına geçti ve doğrulanmış bir varış döndürdü. Koru istasyonunda katalogda 350 m içinde otobüs durağı yok; uygulama hat uydurmak yerine bunu bildiriyor.

**OTA için:** Genel Release içinde `transit-tr-v2.2.0-legacy.apk`, `transit-tr-v2.2.0-modern.apk` ve `transit-tr-v2.2.0-android12plus.apk` isimli aynı sertifikalı dosyalar ve GitHub `sha256` dosya özeti gereklidir. Android 2.2–11 arasında donanım/sürüm uygunluğu değişebilir. Kurulu `versionCode 27` paketine otomatik güncelleme yükseltme sayılmaz; önceki `26` veya altı sürümler için sertifika ve imza uyumu gerekir. Gerçek cihazda yükseltme ve veri koruma ayrıca doğrulanmalıdır.

---

## v2.0.0 — Kapsamlı ulaşım güncellemesi 

**VersionName:** `2.0.0` · **VersionCode:** `24`

- Navigasyon, aktarma takibi ve alternatif güzergâh geliştirmeleri; GPS ve mevcut doğrulanmış hat-durak ilişkileri kullanılır.
- Keşfet ekranında konuma dayalı çevre araması ve navigasyon bağlantıları.
- Katalogda mevcut belediye sağlayıcılarından sıralı durak ayrıntısı; genişletilmiş şehir ve hat araması.
- Ankara trafik verisinin haftalık toplanması ve OTA veri dağıtımı için altyapı; tam filo kapsamı ve gerçek trafik katmanı henüz doğrulanmadı.
- Kayseri resmi hat sayfaları için çift yönlü katalog denetimi eklendi; tam Kayseri kataloğu henüz APK içinde değildir.
- Android 2.2+, 6+, 12+ ve Wear OS için ayrı APK derlemeleri; yeni kalıcı imza sertifikası doğrulaması. Önceki imzadan geçişte bir kez temiz kurulum gerekebilir; önce desteklenen kayıtları yedekleyin.
- RAM hedefi 30 MB altında; bu sürümün fiziksel cihaz ölçümü henüz doğrulanmadı.

**Yayın durumu:** v2.0.0 önceki yayımlanmış sürümdür; aşağıdaki indirme tablosu güncel sürümleri gösterir. Web/PWA, iOS, Windows ve Android TV için yeni bir 2.0.0 paketi bu Android derlemesinin parçası değildir.

## v1.9.0 — OTA, Akıllı Navigasyon ve Modern Arayüz

[**Android ve Wear OS APK'larını indir**](https://github.com/BasicOS2025/transit-tr/releases) · [Derleme sonuçları](https://github.com/BasicOS2025/transit-tr/actions/runs/46436745827)

### Yeni özellikler

- **OTA güncelleme:** Açılışta GitHub Releases kontrolü, Android sürümüne uygun APK seçimi, uygulama içinden indirme, SHA-256 ve imza doğrulaması.
- **Güncelleme yönetimi:** Güncelle / Güncelleme seçenekleri, “Bir daha bu uyarıyı gösterme” kutusu ve Ayarlar → Güncellemeyi denetle / indir.
- **Akıllı yolculuk:** Doğrulanabilir durak varış tahminine göre yaklaşma bildirimi, iniş durağına GPS yakınlığında titreşimli uyarı ve otomatik aktarma takibi.
- **Alternatif güzergâh:** Otobüsün kaçırılmış olabileceği durumda çevrimdışı alternatif rota hesaplanır; rota değişikliği kullanıcı onayıyla yapılır.
- **Son sefer ve aktarma uyarıları:** Geçerli yerel tarife kayıtlarına ve tahmini yolculuk/yürüme sürelerine bağlı risk bildirimi.
- **Harita:** Güzergâh yön okları, kaynak GPS zamanına dayalı güncellik göstergesi ve iyileştirilmiş araç hareket animasyonu.
- **Çevrimdışı navigasyon:** Yakın duraklar arasındaki aktarma araması iyileştirildi. Yerel hat-durak verileriyle rota hesaplanabilir.

### Arayüz ve performans

- Modern, yuvarlatılmış popup'lar ve açık/koyu/AMOLED temaya uyumlu butonlar; Android 2.2–4.4 için yerel sistem pencereleri korunur.
- Hafif OpenStreetMap haritası, kademeli zoom, sınırlı araç animasyonu ve gereksiz çizimlerin azaltılması.
- Android 6+ telefonlarda varsayılan 20 saniyelik canlı takip aralığı; eski Android ve saatlerde kaynak temelli aralık.
- WebView, AndroidX veya yeni ağır arayüz kütüphanesi yok. Toplam RAM hedefi 30 MB altında; 1.9.0 için gerçek cihaz PSS ölçümü henüz doğrulanmadı.

**VersionName:** `1.9.0` · **VersionCode:** `23`

> OTA yalnız telefon APK'larında ve aynı imzalama sertifikasına sahip sürümler arasında çalışır. Mevcut paketlerin imza eşleşmesi ve gerçek cihaz OTA kurulumu henüz doğrulanmamıştır. Uygulamayı kaldırmadan önce desteklenen favori ve sorgu kayıtlarını yedekleyin. Navigasyon uyarıları ön planda çalışır; canlı bilgiler ve son sefer kapsamı kaynak verisine bağlıdır. Üçüncü taraf veri yayın incelemesi [henüz tamamlanmamıştır](legal/README.md).

## 1.8.0 yenilikleri

- **Navigasyon:** GPS ile başlangıç konumu, hedef veya adres arama, Photon/OpenStreetMap yer arama, otomatik otobüs ve raylı sistem rotaları.
- **Aktarmalar:** Sabit aktarma sayısı sınırı yok; mevcut ağdan alternatif hat zincirleri, yaklaşık yolculuk süresi ve kuş uçuşu yürüme mesafesi hesaplanır.
- **Yolculuk takibi:** Seçilen rota bölümünde kalan süre ve durak sayısı; inişe iki ve bir durak kaldığında uyarı.
- **Arayüz:** Harita odaklı kompakt navigasyon, yeniden düzenlenen metro ekranı, aktif menü göstergesi ve Android 12+ AMOLED teması.
- **Ortak kaynak ağacı:** Android 2.2+, 6+ ve 12+ tek `main` dalından derlenir. Yeni ağır SDK veya arayüz kütüphanesi eklenmedi.
- **Web/PWA:** 1.8.0 kaynak kodunda responsive arayüz, Photon, GPS, rota alternatifleri ve navigasyon; Vercel'deki yeni dağıtım henüz doğrulanmadı.

Rota planlama mevcut sıralı hat-durak ilişkilerine bağlıdır. Yürüme çizgileri gerçek yaya yolu tarifi değildir. Çok bölümlü yolculuk takibi şu anda bölüm bölüm başlatılır. Photon kamu servisinin kapasitesi sınırlıdır; yer arama sağlayıcısı ayarlardan değiştirilebilir.

## İndir

| Platform | Sürüm | Paket / bağlantı |
|---|---|---|
| Android 2.2+ (API 8) | 2.4.0 | [APK indir (5.70 MB)](https://github.com/BasicOS2025/transit-tr/releases/download/v2.4.0/transit-tr-v2.4.0-legacy.apk) |
| Android 6+ (API 23) | 2.4.0 | [APK indir (5.74 MB)](https://github.com/BasicOS2025/transit-tr/releases/download/v2.4.0/transit-tr-v2.4.0-modern.apk) |
| Android 12+ (API 31) | 2.4.0 | [APK indir (5.75 MB)](https://github.com/BasicOS2025/transit-tr/releases/download/v2.4.0/transit-tr-v2.4.0-android12plus.apk) |
| Web / PWA | 2.4.0 | [GitHub Pages](https://basicos2025.github.io/transit-tr/) · [API ve veri yolları](#transit-tr-api-ve-veri-yolları) |
| Android TV | 1.7.0 | [TV APK](https://github.com/BasicOS2025/transit-tr/releases/download/v1.7.0/Transit-TR-v1.7.0-android-tv.apk) |
| Wear OS (API 23+) | 2.4.0 | [APK indir (5.74 MB)](https://github.com/BasicOS2025/transit-tr/releases/download/v2.4.0/transit-tr-v2.4.0-wear.apk) |
| iOS | 1.1 beta | [İmzasız IPA](https://github.com/BasicOS2025/transit-tr/releases/tag/v1.1-ios) |
| Windows 7 SP1+ | 1.0 demo | [Kurulum ve ZIP](https://github.com/BasicOS2025/transit-tr/releases/tag/v1.0-windows) |

**Wear OS:** Bağımsız otobüs, metro, navigasyon, katalog, favoriler ve ayarlar ekranları. [Wear OS geliştirme notları](docs/WEAR-1.8.0.md). Son genel saat APK'sı v2.4.0; fiziksel saat testi henüz doğrulanmadı. Android TV, iOS, Windows ve web sürümleri ayrı geliştirilir.

[1.9.0 sürüm notları](https://github.com/BasicOS2025/transit-tr/releases/tag/v1.9.0) · [1.8.0 sürüm notları](https://github.com/BasicOS2025/transit-tr/releases/tag/1.8.0) · [Tüm sürümler](https://github.com/BasicOS2025/transit-tr/releases)

Android paketleri aynı uygulama kimliğini kullanır. Mevcut uygulamayla imza eşleşmediğinde doğrudan üzerine kurulum yapılamayabilir; kaldırmadan önce favorileri yedekleyin. Yayın varlıklarının adları ve boyutları GitHub Releases üzerinden alınmıştır; imzaları ve tüm paketlerin fiziksel cihazdaki işleyişleri bağımsız doğrulanmamıştır. Android 12+, modern ve Wear OS varlıklarının boyutları aynı, ancak GitHub SHA-256 değerleri farklıdır. Yayımlanan APK'ların paket kimlikleri, minSdk ve imzaları ayrıca doğrulanmalıdır.

## Ekran görüntüleri

### Transit TR 1.8.0 ve 1.9.0 — Android 16 (gerçek cihaz)

Gerçek bir Android 16 cihazından alınan uygulama ekran görüntüleri.

| Canlı otobüs takibi | Metro haritası | Navigasyon |
|:---:|:---:|:---:|
| <img src="docs/screenshots/v180/android-otobus.jpg" alt="Ankara canlı otobüs GPS konumları ve durak varışları" width="230"> | <img src="docs/screenshots/v180/android-metro.jpg" alt="Ankara M1-M2-M3 metro hattı ve tahmini tren konumları" width="230"> | <img src="docs/screenshots/v180/android-navigasyon.jpg" alt="Kızılay'dan Meclis durağına rota ve yolculuk takibi" width="230"> |

| Hat ve durak kataloğu | Şehir seçimi |
|:---:|:---:|
| <img src="docs/screenshots/v180/android-katalog.jpg" alt="Ankara çevrimdışı hat ve durak kataloğu" width="230"> | <a href="docs/screenshots/v180/android-sehirler.jpg"><img src="docs/screenshots/v180/android-sehirler.jpg" alt="Desteklenen şehir ve işletme seçeneklerinin tam listesi" height="488"></a> |

Görüntüler AMOLED koyu temadaki gerçek uygulama arayüzünü gösterir. Şehir listesi görseline tıklayarak tam boyutunu açabilirsiniz. Otobüs varışları kaynak servisine bağlıdır; metro konumları ve navigasyon süreleri tahminidir.

<details>
<summary>Önceki sürümlerden web ve temalı ikon görüntüleri</summary>

| Web arayüzü (1.4.0) | Temalı uygulama ikonu (1.4.1) |
|---|---|
| ![Web arayüzünde Bursa haritası ve varışlar](docs/screenshots/v141/web-harita.png) | ![Lawnchair üzerinde tema rengine uyarlanmış Transit TR ikonu](docs/screenshots/v141/android-temali-ikon.png) |

</details>

## Önceki mobil, TV ve Wear OS özellikleri

- Katalog → Yakınımda sonucunda “Haritada göster” ile koordinatlı duraklar haritada açılır; durak seçilip takibe alınabilir veya paylaşılabilir.
- Otobüs ekranındaki Ev / İş kısayollarına kayıtlı durak ve hat atanabilir.
- Ankara metro, Ankaray ve BaşkentRay istasyonlarında son planlı geçiş ve seçilen yaklaşan sefer için hatırlatıcı bulunur. Hatırlatıcı seçilen planlı saati kullanır; canlı gecikmeleri izlemez, Android zamanlaması nedeniyle gecikebilir ve cihaz yeniden başlatıldığında tekrar ayarlanmalıdır.
- EGO raylı sistem saatleri başarılı sorgudan sonra cihazda saklanır; bağlantı kesilirse son kayıt güncelleme tarihiyle gösterilir. Tarife günü eşleşmediğinde eski saatler gösterilmez.
- Ayrı Android TV APK’sında harita ile açılan kumandalı arayüz, ayarlardan yapılandırılan varış panosu ve Android ekran koruyucusu bulunur. Pano kayıtları sayfalar halinde gösterir. Cihazın ekran koruyucusu seçeneklerinden Transit TR seçilmelidir.

- Ayrı Wear OS uygulaması, telefona gerek duymadan saate girilen durak + hat kayıtlarının varışlarını gösterir. Veriler saat açıkken yenilenir; uygulama arka planda sürekli sorgu yapmaz. Kayıtlar cihazlar arasında otomatik eşitlenmez.

## 1.7.0 TV iyileştirmeleri

- Mobilde geçerli durak/hat sorgusu metin veya PNG olarak paylaşılabilir; görsel PNG olarak kaydedilebilir. Son sorgular favorilerden bağımsız temizlenebilir.
- Durak + hat favorileri, katalog yıldızları ve son sorgular JSON yedeğine aktarılıp başka bir cihazda birleştirilebilir; katalog yıldızlarında veri eşleşmesi doğrulanır. Android 2.2’de yedekler İndirilenler klasörüne kaydedilir ve aynı klasörden seçilir.
- Mobil takipte otomatik veya daha düşük sıklıklı yenileme seçilebilir; kaynakların asgari aralığı korunur.
- TV panosunda 30 saniye, 1, 2 veya 5 dakikalık yenileme aralığı seçilebilir.
- Kumanda odağı düğmelerde ve alt menüde görünür. Haritada Seç ile taşıma moduna girilir; Seç veya Geri ile çıkılır.
- TV ayarlarından pano açılabilir, kayıtlar düzenlenebilir ve sistem ayarlarına gidilebilir. Ekran koruyucusu seçiminin sunulması TV üreticisine ve sistem yazılımına bağlıdır.

## Özellikler

- OpenStreetMap üzerinde kaynak otobüs GPS konumları ve seçilen durağa ait varış dakikaları.
- Girilen durağın konumu varsa numarası ve adıyla siyah pin.
- Hat numarasına dokununca aynı haritada renkli rota; katalogda ayrı rota ve sıralı durak ekranı.
- Aşağı kaydırılabilen araç/varış listesi; filo GPS’i ve durak varışları ayrı tutulur.
- Ankara ve İstanbul için metro haritası, istasyon seçimi ve saate dayalı tren konumu tahmini. İzmir’de İZBAN istasyon haritası ve iki istasyon arasında planlı sefer saatleri.
- Ankara metro, Ankaray ve BaşkentRay istasyonlarında EGO Cepte servisinden alınan iki yönlü planlı geçiş saatleri ve kalan dakikalar. Saatler canlı tren konumu veya gecikme verisi değildir.
- Hatlar, duraklar, yakın duraklar ve yıldızlı katalog kayıtları.
- EGO otobüs, metro ve Ankaray saatleri; tek hat veya toplu eşitleme, hafta içi/cumartesi/pazar sütunları ve özel sefer notları.
- En fazla 12 durak + hat sorgusu için ana ekran widget’ı. İlk kullanımda örnek hat eklenmez. Android 6+ üzerinde yeniden boyutlandırılır; Android 2.2’de küçük sabit görünüm kullanılır.
- Son sekiz durak/hat sorgusu ve kayıtlı bir hat için 2, 5 veya 10 dakika kala yaklaşma bildirimi. Ayarlar ekranından bildirimler açılıp kapatılabilir; hat ve süre seçilebilir. Bildirimler sistemin arka plan zamanlaması nedeniyle gecikebilir.
- Açık/koyu tema ve ikonlu Otobüs / Metro / Navigasyon / Katalog / Ayarlar menüsü. Android 8+ uyarlanabilir ikon; Android 13+ ve destekleyen launcher’larda temalı simge.
- WebView, AndroidX veya Google Play Services gerektirmeyen yerel Android arayüzü.

**Metro konumları saat temelli tahmindir; GPS değildir.** Gecikme, iptal ve özel gün değişiklikleri modellenmez. Modeli olmayan raylı hatlarda yalnız istasyon ağı gösterilir. İstanbul’da 26 rota bulunur. Ankara’da M1–M2–M3 birleşik Koru–OSB/Törekent hattı, M4, Ankaray ve 24 istasyonlu BaşkentRay gösterilir. İzmir’de İZBAN için 41 istasyon gösterilir; İZBAN konum modeli bulunmaz. Ayrıntılar uygulamadaki Model bölümündedir.

## Şehirler ve kaynak desteği

Şehir listesi il, ilçe ve işletme kayıtlarını içerir. Iğdır (ASİS 76, uygulama 1076) deneysel olarak seçilebilir. Katalog ve canlı servis doğrulaması birbirinden bağımsızdır.

| Şehir / kaynak | Canlı bilgi | Rota / katalog |
|---|---|---|
| Ankara / EGO | EGO Cepte durak varış tahminleri ve ayrı servisten kaynak GPS’i | EGO sıralı durakları, OSM koordinatlarıyla şematik bağlantı ve EGO saatleri |
| İstanbul / İETT | Durak dakikaları ve ayrı hat filosu GPS’i | İETT / Otobüsüm Anlık geometrisi ve hat durakları |
| İzmir / ESHOT ve İZBAN | ESHOT durak varışları ve GPS; İZBAN için planlı sefer saatleri | Otobüs rotaları ve İZBAN’ın 41 istasyonluk şematik ağı |
| Konya / ATUS | Mobil varışlar ve gerçek araç konumu sorgusu | Mevcut GTFS geometrileri; bu statik verinin tarihi 2025’tir |
| Kocaeli / Kentkart | Durak dakikaları ve GPS | 415 hatlık katalog, çevrimiçi durak araması ve rota |
| Aydın / ASİS | Durak varışları ve seçili hattın ayrı filo GPS’i | 41 hat ve 2.345 duraklık katalog |
| Antalya / Kentkart | Resmî web protokolünün zaman damgalı imzasıyla durak dakikaları ve GPS | 168 hatlık katalog, rota geometrisi ve sıralı duraklar |
| Bursa / BursaKart | Akıllı durak varışları ve bu kayıtlardaki GPS | Çevrimiçi arama, rota geometrisi ve sıralı duraklar |
| Ek ASİS şehirleri | Kaynağın yayımladığı durak varışları ve erişilebiliyorsa ayrı filo konumları | Kaynağın 60 kaydından 32’sinde hat, 13’ünde durak kataloğu alındı |

[ASİS şehirlerinin ayrıntılı destek tablosu](docs/ASIS-CITIES-v140.md). Bir şehrin listede veya katalogda bulunması tüm canlı servislerinin çalıştığı anlamına gelmez. Veri alınamayan şehirde araç, dakika veya koordinat uydurulmaz. Bursa’nın ayrı hat filosu servisi testin bir bölümünde HTTP 400 döndürdü; bu durumda seçili durağa ait dakika ve GPS kayıtları korunur.

Ankara rotaları şematiktir: koordinatı bilinen duraklar sırayla kesintisiz bağlanır. Eksik durağa koordinat atanmaz; bu çizgi gerçek yol geometrisi değildir. Kaynakta dakika yoksa GPS veya kalan durak sayısı dakikaya çevrilmez.


### Şehir durumları — 1 Aralık 2026

| Durum | Şehir / işletme |
|---|---|
| Tam çalışan (tüm özellikler ve cihaz testi doğrulanmış) | Henüz bu ölçütle doğrulanan şehir yok. |
| Eksikleri olan — Kentkart örnek çift yön testi başarılı | Adana, Alanya, Burdur, Çanakkale, Düzce, Edirne, Ereğli (Zonguldak), Kırklareli, Kocaeli, Mardin, Muğla, Niğde, Ordu, Osmaniye, Sivas. Tam katalog ve canlı GPS doğrulanmadı. |
| Eksikleri olan — ASİS hat ve durak kaydı mevcut | Aydın, Balıkesir, Denizli, Diyarbakır, Hatay, Kastamonu, Kütahya, Malatya, Sakarya, Samsun, Tekirdağ, Trabzon, Van. Canlı GPS ve tüm güzergâhlar doğrulanmadı. |
| Eksikleri olan — ASİS yalnız hat kaydı mevcut | Adıyaman, Ağrı, Ankara - Teiaş, Batman, Bayburt Belediyesi, Çorum, Elazığ, Erzincan, Hakkari, Karabük, Kırıkkale, Muş - S.S.51 Koop., Şanlıurfa, Şırnak, Yalova, Yalova - Subaşı, Yalova - Taşköprü, Yalova - Tavşanlı, Zile. Durak kataloğu eksik. |
| Eksikleri olan — diğer kaynaklar | Ankara, İstanbul, İzmir, Konya, Bursa, Kayseri; Antalya (güzergâh testi eksik), Safranbolu (örnek dönüş hatası), Alaplı ve Lüleburgaz (örnek durak araması mevcut). |
| Kataloğu olmayan — ASİS kayıtları | Afyon, Afyon-Çobanlar, Afyon-İscehisar, Ağrı - Doğubeyazıt, Ağrı-Patnos, Bartın, Batman Beşiri, Bingöl, Cizre Koop., Çanakkkale - Umurbey, Gölhisar, Gümüşhane, Gümüşhane-ÖHO, Iğdır, Karaman, Kırşehir, Malatya-Akçadağ, Muş - S.S.55 Koop., Nijerya - Uyo, Siirt, Silopi, Sivas-Divriği, Şırnak - Cizre, Tunceli, Turhal, Üzümören, Yalova-Çınarcık, Zonguldak-Kilimli. Iğdır deneysel olarak seçilebilir; gerçek durak koduyla varış sorgusu ve sunucunun bildirdiği hatlarla GPS denemesi yapılabilir. Canlı sonuç doğrulanmadı. |
| Hiç çalışmayan / testte veri alınamayan | Isparta (bölge kodu doğrulanamadı), Yozgat (örnek arama boş). Bu sonuçlar tüm servislerin kalıcı olarak kapalı olduğunu kanıtlamaz. |

Kaynaklar: [Kentkart gerçek API örnek testi](https://github.com/BasicOS2025/transit-tr/actions/runs/46699520850), [ASİS katalog sayımları (10 Kasım)](docs/ASIS-CITIES-v140.md). Veri alınamayan özellikler çalışıyor olarak gösterilmez.

## Depolama

Yeni sürümde katalog APK’dan akış halinde okunur; ilk açılışta ikinci bir SQLite kopyası oluşturulmaz. Temel katalogdaki **50.211 kayıt**, kimlikler, tam koordinatlar ve sıralı hat-durak ilişkileri korunmuştur. **665 EGO çizelgesi** bütün sefer notlarıyla tek sıkıştırılmış varlıkta tutulur. Önceki veritabanı kopyası temizlenirken favoriler korunur.

- Ortak harita/çevrimiçi rota önbelleği: en fazla **128 KiB**.
- Güncellenmiş EGO saat arşivi: en fazla **64 KiB**; yenilenen önbellekten çıkarılan kayıt için APK’daki çizelge korunur.
- En fazla 200 yıldızlı katalog kaydı ve 12 widget sorgusu.
- APK yaklaşık **5,5 MB**. Android’in ART/Dalvik dosyaları ayrıca ölçülür.

Android 6 emülatöründe APK, ART, veri ve önbellek dahil sistem ölçümü yaklaşık **9,75 MB**, dolu önbellek rezerviyle yaklaşık **9,83 MB** çıktı. Android 2.2 depolama testi de 10.000.000 bayt sınırının altında geçti. Bunlar test edilen emülatörlerin ölçümleridir; başka Android sürümlerinin ürettiği derlenmiş kod boyutu değişebilir. Bu değerler 1.4.0 testine aittir; 1.9.0 için yeniden ölçülmemiştir.

## Kurulum

Yukarıdaki [İndir](#indir) tablosundan cihazınıza uygun paketi seçin.

| Android paketi | minSdk (derleme hedefi) | targetSdk |
|---|---:|---:|
| Legacy | 8 | 8 |
| Modern | 23 | 28 |
| Android 12+ | 31 | 28 |

Üç telefon paketi aynı `org.transittr` uygulama kimliğini kullanır. Wear OS ayrı `org.transittr.wear` paketidir. Play Store dağıtımı hazırlanmadı. CI derlemeleri test anahtarıyla imzalanır; yayımlanan APK'ların imza eşleşmesi ayrıca kontrol edilmelidir.

## Kullanım

1. Şehri seçip durak numarasını girin, Başlat’a dokunun.
2. Tek hat için Hat alanını doldurun; desteklenen sorgularda tüm hatlar için boş bırakın.
3. Listeyi kaydırın; mavi hat numarasına basarak rotayı çizin.
4. Durak ve hattı birlikte widget’a kaydetmek için yıldızı kullanın.
5. Metro, Katalog ve Ayarlar ekranlarından ağ, sefer saati ve tema seçeneklerine ulaşın.
6. Navigasyon sekmesinde Nereden? ve Nereye? alanlarını seçin. Başlangıcı GPS ile veya arayarak belirleyin, hedefi Photon'dan ya da yerel duraklardan seçin, Rota bul'a dokunun. Alternatiflerden uygun rotayı seçip ilgili bölümü takip edin.

| Şehir | Örnek |
|---|---|
| Ankara | `10940`, hat boş veya `481` |
| İstanbul | `205471`, hat `500T` |
| İzmir | `21050` |
| Konya | `27` |
| Kocaeli | `80163` |
| Antalya | `12406`; rota `VL13` |
| Bursa | `3368`; rota `19E` |
| Balıkesir | `3074`; kaynakta o anda bulunan varışlar |

Kaynak sonuçları saate ve sefer durumuna göre değişir. Kaynak konum saati varsa ayrıca gösterilir; veri alınma saati GPS ölçüm saati yerine yazılmaz. Eski veya yenilenemeyen sonuçlar belirtilir. Android harita takibi arka planda durur; widget için sistemin izin verdiği kısa yenileme işleri çalışabilir.

## Web / PWA — GitHub Pages

**Ana adres / Primary web app:** [basicos2025.github.io/transit-tr](https://basicos2025.github.io/transit-tr/)

[Dağıtım iş akışı](https://github.com/BasicOS2025/transit-tr/actions/workflows/github-pages.yml) · [Yerel kurulum ve teknik kapsam / deployment guide](docs/GITHUB-PAGES.md)

GitHub Pages sürümü HTML, CSS ve JavaScript'ten oluşur. Statik arayüz, katalog ve rota hesabı için Node.js sunucusu gerekmez; canlı takip varsayılan olarak Transit TR'nin Vercel veri hizmetine bağlanır. Katalog, yakın durak hesabı ve desteklenen rota hesapları tarayıcıda yürütülür. EGO'nun iki veri yolu, Kocaeli Kentkart, İzmir açık veri ve İstanbul üçüncü taraf varış yolu doğrudan sorgulanmayı dener; bu yolların CORS ve erişim izni gerçek tarayıcıda ayrıca doğrulanmalıdır. Kısıtlı kimlik doğrulamalı servisler doğrudan statik modda çağrılmaz; başarısız sorguya sahte ETA üretilmez. Varsayılan canlı sunucu Ayarlar → Canlı veri sunucusu üzerinden değiştirilebilir veya kapatılabilir; [sunucu CORS yapılandırması](docs/GITHUB-PAGES.md#live-tracking-update--canlı-takip-güncellemesi).

| Özellik | GitHub Pages v2.4.0 |
|---|---|
| Şehir/işletme seçimi | 39 kayıt; kapsam şehir bazında değişir |
| Hat ve durak kataloğu | Paketlenmiş veri; Kocaeli ve Antalya kısmi |
| Yakın duraklar | Yerel koordinat hesabı, 2 km |
| Güzergâh ve navigasyon | Mevcut sıralı durak/şekil verileriyle; şematik bağlantılar belirtilir |
| Sefer saatleri | Paketlenmiş tarifeler, canlı ETA değil |
| Metro | İstasyon ağı ve navigasyon süre modeli; hareketli tren tahmini gösterilmez |
| Canlı varış | Kaynak erişimi ve CORS desteğine bağlı |
| PWA / favoriler | Service worker, yerel kayıtlar ve seçilen şehir için doğrulanmış katalog paketi |
| Toplu tarife eşitleme | Statik barındırmada yok |

Favoriler tarayıcının siteye ait depolamasında kalır; eski Vercel adresindeki favoriler GitHub Pages'e otomatik taşınmaz. Harita karoları ve dış servisler internet gerektirebilir.

### Yerel çalıştırma

Node.js 22+ ile depo kökünden statik sürümü üretin:

```sh
node tools/build_pages.mjs _site
python3 -m http.server 8080 --directory _site
```

Tarayıcıdan `http://127.0.0.1:8080/` adresini açın. Alt dizin dağıtımı için göreli yollar kullanılır. Statik derleme kaynak sağlayıcılara canlı istek göndermez; sunucuya ait kimlik doğrulama dosyalarını yayımlamaz.

## Transit TR API ve veri yolları

### 1. GitHub Pages — statik veri

GitHub Pages **REST API sunucusu değildir**. GitHub Pages adresinin sonuna `/api/v2/live` eklemek canlı API oluşturmaz. Statik dağıtım aşağıdaki dosyaları sunar; `{city}`, `{id}` ve `{line}` yer tutucudur.

| Veri yolu (site köküne göre) | İçerik |
|---|---|
| [pages-data/cities.json](https://basicos2025.github.io/transit-tr/pages-data/cities.json) | Temizlenmiş şehir/işletme listesi ve katalog kapsamı |
| `pages-data/manifest-{city}.json` | Seçili şehrin paket boyutu, SHA-256 ve kayıt sayıları |
| `pages-data/catalog-{city}.gz` | GZIP sıkıştırılmış hat, durak ve mevcut sıralı durak ilişkileri |
| `pages-data/rail-networks.json` | Paketlenmiş raylı sistem ağları |
| `pages-data/rail-estimates.json` | Raylı süre modeli; canlı GPS değil |
| `pages-data/catalog-meta.json` | Yerel katalog ve tarife metadata |
| `pages-data/schedule/{line}.json` | Mevcut EGO tarifesi |
| `pages-data/route-shapes/{id}.dbz` | Varsa sıkıştırılmış güzergâh geometrisi |
| `pages-data/stop-times/{id}.dbz` | Varsa sıkıştırılmış planlı kalkış bilgisi |

Örnek (statik veri, canlı sorgu değil):

```sh
curl -f 'https://basicos2025.github.io/transit-tr/pages-data/cities.json'
curl -f 'https://basicos2025.github.io/transit-tr/pages-data/manifest-0.json'
curl -f 'https://basicos2025.github.io/transit-tr/pages-data/catalog-0.gz' | gzip -dc
```

```js
// Pages uygulamasının kendi dizininden; köke sabitlenmiş /api/v2 yolu kullanılmaz.
const cities = await fetch('./pages-data/cities.json').then(r => {
  if (!r.ok) throw Error('HTTP ' + r.status);
  return r.json();
});
console.log(cities);
```

### 2. Belediye ve ulaşım işletmecisi kaynakları

Android yerel bağdaştırıcıları ve isteğe bağlı Node hizmeti daha geniş kaynak ailesini kullanır. Pages yalnız tarayıcıya uygun veri yollarını dener. Aşağıdaki veri uçları kaynakta yer alır; kimlik bilgileri, özel başlıklar veya erişim engeli aşma yöntemleri yayımlanmaz.

| Kaynak | Veri yolu örneği | GitHub Pages |
|---|---|---|
| Ankara EGO | `https://egocptngapi.ego.gov.tr/api/arrivals?stopId={stop}` | Durak ETA; CORS'a bağlı, bu uçtan GPS yok |
| İzmir açık veri | `https://openapi.izmir.bel.tr/api/iztek/duragayaklasanotobusler/{stop}` | Kalan durak sayısı; dakika değildir |
| İstanbul Otobüsüm Anlık | `https://otobusum.metkm.win/v1/stop/{stop}/arrivals?city=istanbul` | Üçüncü taraf; CORS'a bağlı |
| İstanbul İBB / İETT | `https://api.ibb.gov.tr/iett/FiloDurum/SeferGerceklesme.asmx` | SOAP filo GPS; Pages modunda çağrılmaz |
| İzmir ESHOT mobil | `https://appapi.eshot.gov.tr/api/Transportation/getVehiclesByStationCode/{stop}` | Yetkili istemci gerekir |
| Konya ATUS | `https://atus-api.konya.bel.tr/api/AtusService/atusTahmin` | Yetkili istemci gerekir |
| Kentkart | `https://service.kentkart.com/rl1/api/bus/closest` | Statik katalog; canlı bağdaştırıcı Pages dışında |
| ASİS | `https://webservice.akillibiletim.com/AbysCoreApiv2/Avl/Get/StationApproachingVehicles` | Statik katalog; canlı bağdaştırıcı Pages dışında |
| BursaKart | `https://bursakartcoreapi.abys-web.com/alm/get/smartstationinfo` | Statik katalog; canlı bağdaştırıcı Pages dışında |
| İZBAN | `https://openapi.izmir.bel.tr/api/izban/sefersaatleri/{from}/{to}` | Planlı saat; CORS'a bağlı |
| Metro İstanbul | `https://api.ibb.gov.tr/MetroIstanbul/api/MetroMobile/V2/GetServiceStatuses` | Duyuru; CORS'a bağlı |

Android telefonda **Ayarlar → Metro İstanbul duyuruları** veya İstanbul Metro ekranında **Bilgi → Hat duyuruları** ile aktif yayımlanmış duyurular görüntülenebilir. Favori filtresi cihazda çalışır; sorgu kullanıcı konumu veya favori listesi göndermez. Kaynak güncellemesi gösterilir. Eşleşme yoksa ya da kaynak alınamıyorsa normal sefer garantisi verilmez. Otomatik arka plan bildirimi bu ekranda yoktur.

**Tam referans:** [Türkçe API dokümantasyonu](docs/CITY-API-TR.md) · [English API documentation](docs/CITY-API-EN.md). Android kaynak kayıtları 87 şehir/işletme kimliği içerir; 60 seçilebilir, 27 gizli/eski kayıttır. Bu sayılar Pages paketindeki 39 kayıtla aynı değildir; bütün şehirlerin canlı çalıştığını göstermez. Kayseri için doğrulanmış sabit canlı API yoktur; yetkili GTFS-RT yapılandırması gerekir.

### 3. İsteğe bağlı Transit TR REST API (v2)

Yerel sunucu: `npm run web:start` (Node.js 22+). API kökü: `http://127.0.0.1:8080/api/v2/`. Bu HTTP hizmeti Pages'in parçası değildir. Kaynaktaki alternatif sunucu dağıtımı mevcut bağdaştırıcıları doğrudan çağırabilir; ayrı Vercel upstream zorunluluğu yoktur. Herhangi bir uzaktaki REST dağıtımının güncel erişilebilirliği burada garanti edilmez.

| Uç nokta | Parametreler | İşlev |
|---|---|---|
| GET `health` | — | Sürüm ve çalışma zamanı |
| GET `cities` | — | Şehir/işletme listesi |
| GET `live` | `city, stop, line?, direction?` | Kaynak varış ve varsa GPS |
| GET `catalog` | `city, kind, q, offset` | Hat/durak; 50 kayıt/sayfa |
| GET `nearby` | `city, lat, lon` | Yakın duraklar |
| GET `route` | `city, line, direction?, variant?` | Hat geometrisi ve duraklar |
| GET `journey` | `city, kind, line, direction?, variant?` | Tek hat navigasyonu |
| GET `rail` | `city, line?` | Raylı ağ ve model |
| GET `stop-times` | `city, stop` | Planlı kalkış |
| GET `schedule` | `line, refresh?` | EGO tarifesi |
| GET `izban-times` | `from, to` | İZBAN tarifesi |
| GET `statuses` | — | Metro İstanbul duyuruları |
| GET `offline-manifest` | `city?` | Katalog paket metadata |
| GET `offline` | `city` | GZIP katalog |
| GET/POST `sync` | `cancel=1` (POST) | Kalıcı Node sunucusunda toplu EGO eşitlemesi |

```sh
curl -f 'http://127.0.0.1:8080/api/v2/health'
curl -f 'http://127.0.0.1:8080/api/v2/catalog?city=0&kind=routes&q=481&offset=0'
curl -f 'http://127.0.0.1:8080/api/v2/journey?city=0&kind=rail&line=M123'
```

Şehir kimliği, hat kodu, durak ve yön ayrı alanlardır. Ankara `0`, İstanbul `1`, İzmir `2`, Kocaeli `3`, Konya `6`, Aydın `7`, Antalya `8`, Bursa `9`, Kayseri `10`; istemciye göre kapsam değişir. Gidiş `G`, dönüş `D`. Ankara durak numarası 5 hanelidir. `400` geçersiz girdi, `404` yol/veri yok, `405` yöntem hatası, `429` geri çekilme, `502` kaynak hatası, `503` hizmet kullanılamıyor. Sunucuya ait kota ve kaynak izinleri geçerlidir. Sabit IP kotası uygulanıyor varsayılmamalıdır; gereksiz sorgu döngülerinden kaçının. [Node hizmeti rehberi](web-service/README.md) · [Kaynak izinleri](legal/README.md).

## Kaynak kod ve derleme

| Klasör | İçerik |
|---|---|
| `android-legacy/src/org/transittr` | Üç Android paketinin paylaştığı Java arayüzü, navigasyon ve veri istemcileri |
| `android-modern/src/org/transittr` | Modern widget, bildirim ve Android 12+ ayarları |
| `android-legacy/assets` | Sıkıştırılmış katalog, raylı ağ ve sefer saatleri |
| `android-tests` | Emülatör, canlı sorgu, widget ve depolama testleri |
| `web` | Güncel web arayüzü: `live-app.js`, `map.js`, `journey.js`, `places.js`, `sw-v140.js` |
| `web-service` | Bağımsız Node HTTP/API servisi ve paketlenmiş veri |
| [`windows`](windows/README.md) | Windows 7 SP1 ve üstü için çevrimdışı katalog ve canlı varış uygulaması |
| [`ios`](ios/README.md) | iOS uygulaması, planlı kalkış bildirimleri ve widget hedefleri |
| `tools` | Derleme, veri dışa aktarımı ve test çalıştırıcıları |
| `docs` | Kaynaklar, destek tablosu ve test günlükleri |

[Android derleme rehberi](docs/BUILD-v1.md) ortam değişkenlerini açıklar. Java/ECJ, Android SDK aapt/R8/zipalign/apksigner ve kendi imza anahtarınız gerekir. Gradle ve AndroidX kullanılmaz. Modern pakette API 26+ platform jar gerekir; testte API 34 kullanıldı.

```powershell
# Sıkıştırılmış varlıkları ham kaynaktan yeniden üretmek için:
python tools/build_stream_catalog.py
python tools/export_web_data.py

# Rehberdeki ortam değişkenlerini ayarladıktan sonra:
$env:ANDROID_VARIANT='modern'
python tools/build_android.py
$env:ANDROID_VARIANT='legacy'
python tools/build_android.py
$env:ANDROID_VARIANT='android12plus'
python tools/build_android.py
```

v2.4.0 telefon çıktıları `dist/transit-tr-v2.4.0-modern.apk`, `dist/transit-tr-v2.4.0-legacy.apk` ve `dist/transit-tr-v2.4.0-android12plus.apk` olur. `ANDROID_VARIANT=wear` ile ayrı Wear OS paketi derlenir. Test APK’sında `ANDROID_TESTS=1` kullanılır; normal derlemede bu değişken kaldırılmalıdır. `backend` ve eski `web/app.js` / `core.js` dosyaları önceki Go/PWA prototipine aittir; güncel web servisini `web-service/server.mjs` çalıştırır.

## Testler

**v2.4.0:** [Kalıcı imzalı Android/Wear derlemesi](https://github.com/BasicOS2025/transit-tr-signing/actions/runs/49023849879) (özel depo), [web sözleşme testleri](https://github.com/BasicOS2025/transit-tr/actions/runs/49023174871) ve [GitHub Pages dağıtımı](https://github.com/BasicOS2025/transit-tr/actions/runs/49023174846) başarılı. Pages derleme ve dağıtım başarısı, canlı sağlayıcı erişimi veya bütün tarayıcı işlevlerinin doğrulandığı anlamına gelmez.


1.9.0 için [dört Android/Wear OS CI derlemesi](https://github.com/BasicOS2025/transit-tr/actions/runs/46436745827) başarıyla tamamlandı: legacy, modern, android12plus ve wear. Çevrimdışı rota testleri ve APK sürüm/minSdk kontrolleri geçti. Yayımlanan APK'ların CI çıktılarıyla birebir eşleşmesi, kalıcı üretim imzası, gerçek cihaz OTA kurulumu ve 30 MB toplam RAM hedefi ayrıca doğrulanmalıdır.

1.8.0 için [üç Android CI derlemesi](https://github.com/BasicOS2025/transit-tr/actions/runs/46274814780) başarılı oldu. Dört aktarmalı beş hatlı rota ve ters yön kontrolü sentetik ağ testinden geçti. Android 16 gerçek cihazında 1.8.0 otobüs, metro, navigasyon, katalog ve şehir seçimi ekranlarının çalıştığı yukarıdaki ekran görüntüleriyle gösterildi. Kapsamlı cihaz uyumluluğu, RAM/depolama ölçümü ve yeni web dağıtımı henüz doğrulanmadı. Önceki sürüm testleri aşağıdadır.

```sh
python tests/stream_catalog.test.py
node --test web-service/test/*.test.mjs
# Web servisi açıkken, Playwright geliştirme bağımlılığıyla:
node tests/web.test.cjs
# Uygulama ve test APK’sını önce emülatöre kurun:
python tools/run_map_tests.py emulator-5558 --test-class ExpandedCitiesCheck --output test-results
python tools/run_map_tests.py emulator-5556 --test-class StorageCheck --output test-results
```

1.4.1 Android 16’da açıldı; uyarlanabilir ikon ve tek renkli katman sistem üzerinden, temalı ikon görünümü Lawnchair üzerinde doğrulandı. İZBAN web ekranında 41 istasyon ve planlı sefer sorgusu, servis testleriyle birlikte doğrulandı. Android 2.2 ve 6 paketleri derlendi; 1.4.1’in İZBAN ekranları bu emülatörlerde ayrıca test edilmedi.

## Veri, gizlilik ve lisans

Transit TR belediyelerin resmî uygulaması değildir. Hesap, reklam ve analiz SDK’sı bulunmaz. Sorgular ilgili işletmeci servislerine ve İstanbul’da kullanılan aracı API’ye; harita istekleri OpenStreetMap’e gider. Konum izni yakın duraklar, GPS başlangıç noktası ve aktif yolculuk takibi için kullanılır. Photon'a arama metni ve seçili şehir gönderilir; cihazın GPS başlangıcı doğrudan Photon'a gönderilmez. Photon ve OSM verisi için ilgili sağlayıcı şartları ve atıf yükümlülükleri geçerlidir. Kart bakiyesi veya ödeme hizmeti bulunmaz.

**Bu sürümde TLS sertifika zinciri ve sunucu alan adı doğrulaması açıktır.** Eski Android sürümlerinde açıkça paketlenmiş güven kökleri kullanılır; sunucunun gönderdiği bir kök kendiliğinden güvenilir sayılmaz.

Kod [Apache-2.0](LICENSE) lisanslıdır. Material Icons, Geist, Bouncy Castle ve Otobüsüm Anlık bildirimleri [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) dosyasındadır. Belediye/işletmeci verilerinin lisansları kod lisansından ayrıdır; OSM verileri ODbL kapsamındadır. Üçüncü taraf APK’lar, decompile edilmiş kod ve native binaryler dağıtım kaynak paketine dahil edilmez; ulaşım protokolleri yeni Java/JavaScript istemcilerinde uygulanmıştır.

## Yayıncı, bağımsız forklar ve sorumluluk

Yayıncı: Ata Köse — atakose2012@gmail.com. [Gizlilik ve kişisel veriler](docs/PRIVACY-TR.md) · [Kullanım ve sorumluluk bildirimi](docs/TERMS-TR.md).

Bağımsız forklar, değiştirilmiş/yeniden imzalanmış APK’lar ve üçüncü kişilerin dolandırıcılık, kimlik avı veya diğer hukuka aykırı kullanımları onaylanmaz. Hukuken izin verilen en geniş ölçüde, yayıncının/katkıcıların kontrolü dışındaki bu ürünler ve bağımsız fiiller için sorumluluk üstlenilmez. Kasıt, ağır kusur ve kanunen kaldırılamayan sorumluluklar saklıdır. Bu bildirim Apache-2.0 haklarını daraltmaz ve eksik sağlayıcı izninin yerine geçmez.

İlk açılışta gizlilik ve sorumluluk bildirimi birlikte açılır. “Okudum, devam et” ile bir defalık cihaz/tarayıcı kaydı tutulur; kapanış, çıkış veya bildirim yükleme hatası okundu sayılmaz. Metin Ayarlar’dan tekrar açılabilir. Uygulama/site verileri temizlenirse yeniden gösterilir. Bu kayıt açık rıza veya haklardan feragat değildir. Projemi beğendiyseniz star atabilirsiniz. Eğer modifiye edip, kendinize yayınlamak istiyorsanız forklayabilirsiniz.
