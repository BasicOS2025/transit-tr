# Transit TR v2.4.0 — Akıllı ve kişiselleştirilmiş ulaşım

Android telefon ve Wear OS: versionName `2.4.0`, versionCode `29`.

## Yenilikler / What's new

- Kırmızı durak tabelaları için çevrimdışı OCR ve iyileştirilmiş fotoğraf işleme.
- Şehre göre tam/öğrenci ve aktarma ücretleri, kişisel abonman ve bütçe tahminleri.
- Ankara'da tanımlı metro/ring aktarmaları için ücretsiz geçiş kuralları; hesaplar tahminidir.
- İsteğe bağlı gerçek yaya güzergâhı, kilit ekranı özeti ve arka plan yolculuk takibi.
- Otobüs birikmesi, kaynak varış tahmini tutarlılığı ve güzergâh sapması uyarıları.
- Yerel öğrenme: yalnız etkin ve görünür navigasyon ekranında, isteğe bağlı; ayarlardan kapatılabilir ve sıfırlanabilir.
- Türkçe/İngilizce geliştirici ve şehir API dokümantasyonu.
- Android doğrudan işletmeci bağdaştırıcıları; GitHub Pages web/PWA, statik katalog ve isteğe bağlı canlı veri hizmeti.

## Paketler

Legacy (Android 2.2+), Modern (Android 6+), Android 12+ ve Wear OS. Kalıcı imza sertifikası, paket kimliği, versionCode ve SHA-256 yayın iş akışında doğrulanır.

## Durum ve sınırlamalar

Güncel özel imzalama çalışması: [49023849879](https://github.com/BasicOS2025/transit-tr-signing/actions/runs/49023849879). Kaynak: `6c1766b84b75fd82546ccfa98cfa4a341dbb7e15`. Dört imzalı test paketi oluşturuldu. Fiziksel cihaz OCR, uzun navigasyon, pil ve RAM ölçümleri ayrıca doğrulanmalıdır. Kaynak erişimi ve sefer durumu canlı veriyi etkiler; tarifeler canlı GPS değildir. GitHub Pages dağıtımı başarılı, ancak Vercel canlı veri arka ucu son denemede Git erişim hatası verdi. Bu sürüm notları sağlayıcı izni veya genel dağıtım onayı değildir.

[Web/PWA](https://basicos2025.github.io/transit-tr/) · [Geliştirici belgeleri](https://github.com/BasicOS2025/transit-tr/blob/main/docs/DEVELOPER.md) · [Yayın incelemesi](https://github.com/BasicOS2025/transit-tr/blob/main/legal/README.md)
