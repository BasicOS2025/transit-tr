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

Pages canlı sorguları doğrudan kullanıcının tarayıcısından belediye/işletmeci API'lerine gönderir; Transit TR/Vercel proxy'si kullanılmaz. EGO yeni durak varışı ve mobil GPS, İzmir açık veri, Kocaeli Kentkart ve mevcut üçüncü taraf İETT uçları doğrudan denenir. EGO ve İETT uçları Pages originine CORS izni vermediğinden, HTTP 200 dönseler bile tarayıcı yanıtı okuyamaz; EGO tarafında belediyenin CORS başlığını açması veya kullanıcı isteğiyle bir proxy kullanılması gerekir. İzmir ve Kocaeli uçları incelenen yanıtlarda CORS izni döndürdü. Sağlayıcı politikası ve erişim şehirden şehre değişir.

Live Pages queries are sent from the user's browser directly to municipal/operator APIs; no Transit TR/Vercel relay is used. The EGO and IETT endpoints checked here do not permit the Pages origin through CORS, so browsers cannot read their responses even when the APIs return HTTP 200. EGO must allow the Pages origin, or the user must explicitly choose a proxy. The checked Izmir and Kocaeli endpoints do return CORS permission. Provider access can change.

## Browser-direct live transport

The Pages client never calls a Transit TR/Vercel live API. It contacts the selected provider directly from the user's browser. Browser CORS policy still applies and cannot be bypassed by client code.
