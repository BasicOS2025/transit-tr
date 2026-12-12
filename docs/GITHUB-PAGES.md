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

Pages önce doğrudan EGO yeni durak varışı ve mobil GPS uçlarını paralel dener; bir kaynak hata verirse geçerli diğeri korunur. Kocaeli Kentkart açık veri yolu da denenir; CORS veya erişim yetkisi garanti değildir. İzmir açık veri ve İETT üçüncü taraf yolu korunur. Ayarlar → Canlı veri sunucusu üzerinden isteğe bağlı, kullanıcı tarafından yetkilendirilmiş HTTPS Transit TR hizmeti seçilebilir. Varsayılan kapalıdır; Vercel adresi sabitlenmemiştir. İstemci önce doğrudan kaynakları dener, hata halinde yapılandırılmış sunucuya yalnız şehir/durak/hat/yön yollar. Sunucuda `TRANSIT_PAGES_LIVE=1` ile yalnız `/api/v2/live` için `https://basicos2025.github.io` CORS izni etkinleşir. CORS kimlik doğrulaması değildir; hizmeti yayınlamadan önce sağlayıcı yetkileri, kötüye kullanım koruması ve hız sınırları yapılandırılmalıdır. Bu değişiklik harici sunucu kurmaz veya belediye tarafında CORS ayarı değiştirmez. 

Pages tries the two EGO data endpoints and Kocaeli Kentkart data path directly; valid partial results remain available. Optional user-configured HTTPS Transit TR server fallback is off by default. Enable `TRANSIT_PAGES_LIVE=1` on your authorized server for read-only Pages CORS. CORS is not authentication. No external server is deployed by this change; provider access must be verified.

## Hybrid production transport

GitHub Pages remains the primary UI and static-data host. Live queries default to `https://transit-tr.vercel.app/api/v2/live` and fall back to browser-direct public endpoints if the backend fails. Users can override the HTTPS origin or turn it off in settings. Only city/stop/line/direction are sent. Vercel production requires `TRANSIT_PAGES_LIVE=1`. The server uses an exact Pages CORS origin and a best-effort instance-local request limit; CORS is not authentication. No generic proxy, no upstream credentials exposed to browsers. Provider permissions remain subject to existing review. Earlier descriptions of the fallback being off by default refer to the preceding static-only design.
