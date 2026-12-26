# GitHub Pages — Web/PWA v2.4.0

Türkçe / English

Adres / URL (Pages etkinse / once enabled): https://basicos2025.github.io/transit-tr/

## Dağıtım / Deployment

Repository Settings → Pages → Build and deployment → Source: GitHub Actions. Run the **Deploy Transit TR static Web/PWA to GitHub Pages** workflow. The build uses Node 22 and `node tools/build_pages.mjs _site` from the root. Only the allowlisted frontend and curated catalogue snapshots are uploaded; no server code, provider credential bootstrap files or signing keys. GitHub Pages is static hosting; there is no Node backend or Vercel dependency in the generated site.

Depo kökünden derlenir. Yalnız arayüz ve mevcut kataloglardan seçilmiş veri paketleri yayımlanır. Yerel Node sunucusu ve Vercel alternatifleri korunur, Pages onları çağırmaz. Alt dizin (`/transit-tr/`) uyumu için göreli URL ve service worker scope kullanılır. Şehir seçimi, katalog, yakın duraklar, mevcut sıralı durak/şekil rotaları, paketli tarifeler, raylı sistem ağları, favoriler ve PWA desteklenir. Raylı araç konumu simülasyonu Pages modunda gösterilmez; süre modeli raylı navigasyonda kullanılabilir. EGO durak ETA, İzmir açık veri ve İETT üçüncü taraf varış servisi tarayıcıdan doğrudan denenir; CORS veya kaynak erişimi nedeniyle çalışmayabilir. Diğer kısıtlı/kimlik doğrulamalı servisler Pages modunda çağrılmaz. İETT hizmeti resmî belediye API'si değildir. Canlı kaynak yoksa açık hata gösterilir, dakika uydurulmaz. Toplu tarife yenilemesi yoktur; paketli çizelge kullanılır.

Static features: city selection, catalogue, nearby stops, available ordered-stop/shape routes, bundled schedules, rail network, favourites and PWA. The static mode does not display simulated train positions; rail journey timing can use the bundled model. Browser-direct EGO arrivals, Izmir open-data and existing third-party IETT arrival paths are attempted only on demand; CORS and access permissions can prevent them from working. Restricted authenticated providers are not called in Pages mode. Missing coverage is explicit. No bulk schedule refresh, no anonymous CORS relay, no copied tokens. The source permission review remains pending; packaging existing catalogue snapshots is not new upstream permission. Verify deployment and real browser/provider access separately.

## Local test / Yerel test

```sh
node tools/build_pages.mjs _site
python3 -m http.server 8080 --directory _site
```

Open localhost:8080. To test project-relative paths, serve the parent directory and visit /_site/. Browser local storage belongs to the origin; old Vercel favourites do not automatically migrate to github.io.

## Live tracking update / Canlı takip güncellemesi

Pages canlı sorguları varsayılan olarak `https://transit-tr.vercel.app/api/v2/live` üzerinden ilgili belediye/işletmeciye gider; Vercel kullanılamazsa tarayıcı açık doğrudan sağlayıcı uçlarını dener. Yalnız şehir, durak, hat ve yön sunucuya iletilir. Sunucuda `TRANSIT_PAGES_LIVE=1` ayarı, salt okunur canlı uç için `https://basicos2025.github.io` CORS erişimini açmalıdır. Bu ayar kapalıysa veya Vercel erişilemiyorsa EGO gibi CORS izni vermeyen sağlayıcılar doğrudan fallback'te tarayıcıdan okunamaz.

Pages live queries use `https://transit-tr.vercel.app/api/v2/live` by default, then fall back to browser-direct provider endpoints if the server is unavailable. Only city, stop, line and direction are sent to the server. Set `TRANSIT_PAGES_LIVE=1` on the server to permit the exact Pages origin for this read-only endpoint. If that setting is disabled or Vercel is unavailable, providers without CORS permission cannot be read by the direct browser fallback.

## Hybrid live transport

GitHub Pages hosts the UI and static data; the live API defaults to the Transit TR Vercel service, with a browser-direct provider fallback. No provider credentials are sent to the browser.
