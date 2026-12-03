# Transit TR v2.2.0 — Yolculuk Radarı ve Akıllı Canlı Takip

**Sürüm adı:** 2.2.0  
**Android versionCode:** 27  
**Kaynak:** BasicOS2025/transit-tr (main, sürüm adı düzeltmesi dahil)

## Yenilikler
- Yolculuk Radarı: doğrulanabilen canlı binişle alternatif güzergâhları karşılaştırma
- Yetişebilir miyim? ve kişisel yürüyüş hızı: güvenli olmayan koşma önerisi vermeden yaklaşık yetişme değerlendirmesi
- Yağmurdan Kaçış, Konfor Radarı ve Akıllı Çıkış Saati
- Aktarma ve Son Sefer Koruması; Zaman Makinesi; Yolculuk Karnesi
- Hayalet Araç Tespiti, Akıllı Pusula, Tünel Modu ve Sessiz Navigasyon
- Akıllı Canlı Takip: durağa özgü kaynak güncelliği, sonraki araç, hareket geçmişi, yaklaşma uyarıları, alternatif duraklar
- Kamera ile durak numarası okuma iyileştirmeleri ve Konforlu Yürüyüş için OpenStreetMap yaya güzergâhı kayıtları

### Veri güvenilirliği ve sınırlar
Canlı sefer verisi olmayan veya güncelliği doğrulanamayan yerde süreler kesin bilgi olarak sunulmaz. Doluluk, araç iptali, kaldırım/geçit güvenliği, asansör kullanılabilirliği ve tahmini seyahat süresi garanti edilmez. Özellikler şehir ve işletmeci verisine bağlıdır.

### Platform ve imza
Özel depodaki Actions [derlemesinde](https://github.com/BasicOS2025/transit-tr-signing/actions/runs/47138610659) Android 2.2+ (Legacy), Android 6+ (Modern), Android 12+ ve Wear OS APK'ları kalıcı imzayla doğrulanmıştır. Dağıtımda sadece `release-signed` APK'ları kullanılmalıdır. Geçici `candidate` APK'ları yüklemeyin.

Güncelleme için önceki paketle **aynı kalıcı sertifika** ve **daha büyük versionCode** gereklidir. Bu sürümün versionCode'u 27'dir. Aynı versionCode taşıyan başka bir kurulum üzerinde otomatik yükseltme garanti edilmez. Gerçek cihazda uygulama verilerinin korunması test edilmeden uygulamayı kaldırmayın.

### Herkese açık yayın durumu
Projedeki [yayın ön kontrolü](../legal/README.md) üçüncü taraf ulaşım verisi hakları ve paket incelemesi henüz tamamlanmadığından `public_release: blocked` durumundadır. Sadece başarılı test ve imza, herkese açık yayımlama izni değildir.

Dağıtım onayı sağlandığında GitHub Release tag'i `v2.2.0` olmalı; OTA için şu adlar ve GitHub'ın `sha256:` asset özetleri kullanılmalıdır:

- `transit-tr-v2.2.0-legacy.apk`
- `transit-tr-v2.2.0-modern.apk`
- `transit-tr-v2.2.0-android12plus.apk`
- `transit-tr-v2.2.0-wear.apk`
- `SHA256SUMS.txt`

**Bu dosya yayımlanmış bir Release'in yerine geçmez.** Dağıtım onayı ve GitHub'a imzalı APK yüklemesi ayrıca gerekir.
