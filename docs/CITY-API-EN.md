# Transit TR v2.4.0 — Cities and API endpoint reference

[Türkçe](CITY-API-TR.md) · [Developer documentation](DEVELOPER.md)

Source reference: `d40bbd685d4dad24b58458c7c826c4ce81ddb8fc`. This inventory records paths found in source, not proof of live operation, public API availability, access permission or redistribution rights. 87 Android CityRegistry city/operator records (60 selectable, 27 hidden/legacy). Districts and operators are separate entries, not a province count. Other clients can have different coverage. No live operator requests were made for this document.

## 1. Transit TR HTTP API v2

Local development: `npm run web:start` from the repository root, default `http://127.0.0.1:8080`. Vercel client path: `/api/v2/<route>`. The following routes were inspected in [server.mjs](../web-service/server.mjs). IDs in examples are placeholders. GET unless otherwise specified; city defaults to 0. The cities response is not evidence of current operator uptime.

| Path | Parameters | Purpose / evidence |
|---|---|---|
| `/api/v2/health` | — | Service status |
| `/api/v2/cities` | — | City/operator records |
| `/api/v2/live` | city, stop, line?, direction? | Stop arrivals and available source positions; Istanbul 45s, others 15s cache |
| `/api/v2/catalog` | city, kind=routes/stops, q, offset | Search, pagination and validation |
| `/api/v2/nearby` | city, lat, lon | Nearby stops; 60s cache |
| `/api/v2/route` | city, line, direction?, variant? | Route geometry; 1h cache |
| `/api/v2/journey` | city, line, kind=bus/rail, variant?, direction? | Ordered journey stops; 5min cache |
| `/api/v2/rail` | city, line | Rail network/model |
| `/api/v2/stop-times` | city, stop | Scheduled departures, not live ETA |
| `/api/v2/schedule` | line, refresh? | EGO timetable |
| `/api/v2/izban-times` | from, to | IZBAN station-pair times; 5min cache |
| `/api/v2/statuses` | — | Metro Istanbul notices; 60s cache |
| `/api/v2/sync` | GET status, POST start, POST cancel=1 | EGO timetable synchronization |
| `/api/v2/offline-manifest` | city? | Catalogue package metadata |
| `/api/v2/offline` | city | Compressed catalogue; 404 if absent |

Examples (local Transit TR service; check source permission before live provider queries):
```sh
curl 'http://127.0.0.1:8080/api/v2/cities'
curl 'http://127.0.0.1:8080/api/v2/catalog?city=0&kind=stops&q=Kizilay&offset=0'
curl 'http://127.0.0.1:8080/api/v2/offline-manifest?city=3'
```

Live stop IDs: 1–8 digits; Ankara exactly five. Use catalogue line/direction IDs; display line and route variant may differ. HTTP 400 indicates invalid input, 404 missing resource/package; upstream errors and empty results do not prove that no service runs. Vercel forwarding and the Go v1 service are separate layers.

## 2. Provider endpoint inventory

Base URLs and data paths are listed below; braces denote placeholders. For mobile services only observed **data** paths are documented. Credentials, token issuance, signing algorithms, private header values and access-control workarounds are excluded. Use only authorized access and permitted datasets.

### Ankara — EGO (0)

Source: EgoMobile.java, EgoRealtime.java, EgoRailClient.java, EgoSchedule.java

| Method | URL / path | Data |
|---|---|---|
| GET | `https://egocptsrvand.ego.gov.tr/mblSrv14/service.asp?FNC=Otobusler&VER=3.1.0&LAN=tr&DURAK={stop}` | Mobile stop result, all lines |
| GET | `https://egocptsrvand.ego.gov.tr/mblSrv14/service.asp?FNC=Otobus&VER=3.1.0&LAN=tr&DURAK={stop}&HAT={line}` | Selected line |
| GET | `https://egocptngapi.ego.gov.tr/api/arrivals?stopId={stop}` | Stop arrivals |
| GET | `https://egocptsrvand.ego.gov.tr/hibrit/action.asp?FNC=DuraklardanGecisSaatleri&HAT={line}` | Rail schedule |
| GET | `https://www.ego.gov.tr/hareketsaatleri?hat_no={line}` | Official timetable and ordered stops |

GPS and arrivals are separate evidence. Mobile table may contain arac_no, hat_kisa_kod/hat_no, lat/lng, konum_tarihi and saniye. arac_no=- is scheduled, not a GPS vehicle; seconds >=999000 may denote passed service. New arrivals failure can fall back to mobile results with a notice. Stop ID is five digits. Weekly traffic research is separately gated; these routes are not established as a complete fleet feed.

### İstanbul — İETT (1)

Source: IettClient.java, RouteRepository.java

| Method | URL / path | Data |
|---|---|---|
| GET | `https://otobusum.metkm.win/v1/stop/{stop}/arrivals?city=istanbul` | Stop ETA |
| GET | `https://otobusum.metkm.win/v1/stop/{stop}?city=istanbul` | Stop lines |
| GET | `https://otobusum.metkm.win/v1/route-stops/{line}?direction={direction}&city=istanbul` | Ordered stops |
| GET | `https://otobusum.metkm.win/v1/routes/{line}?city=istanbul` | Route geometry |
| GET | `https://otobusum.metkm.win/v1/bus-locations/{line}?city=istanbul` | Fleet position fallback |
| POST SOAP | `https://api.ibb.gov.tr/iett/FiloDurum/SeferGerceklesme.asmx` | GetHatOtoKonum_json; HatKodu |
| GET | `https://api.ibb.gov.tr/MetroIstanbul/api/MetroMobile/V2/GetServiceStatuses` | Rail notices |

Otobüsüm Anlık is a third-party service, not the official IETT API. SOAP fleet positions are not stop ETA. Preserve G/D direction and ordered-stop matching. Local geometry fallback may be schematic.

### İzmir — ESHOT / İZBAN (2)

Source: EshotClient.java, TrackingClient.java

| Method | URL / path | Data |
|---|---|---|
| GET | `https://appapi.eshot.gov.tr/api/Transportation/getVehiclesByStationCode/{stop}` | Mobile arrivals (restricted) |
| GET | `https://openapi.izmir.bel.tr/api/iztek/duragayaklasanotobusler/{stop}` | Public service fallback |
| GET | `https://openapi.izmir.bel.tr/api/izban/sefersaatleri/{from}/{to}` | IZBAN times |

Mobile data may include lineCode, durationToTarget, targetStationId, currentLocation and gpsTime. Public KalanDurakSayisi is a stop count, not minutes; observe KoorX/KoorY coordinate semantics. See SOURCES-v1.md for official CSV and license. The mobile path may require authorized access.

### Konya — ATUS (6)

Source: KonyaClient.java, TrackingClient.java

| Method | URL / path | Data |
|---|---|---|
| POST | `https://atus-api.konya.bel.tr/api/AtusService/atusTahmin` | Stop ETA (restricted) |
| POST | `https://atus-api.konya.bel.tr/api/AtusService/getAracBilgi` | Vehicle position (restricted) |

Data contains ARAC_NO, HAT_NO, HAT_ADI and TAHMINI_SURE; position data uses SON_ENLEM, SON_BOYLAM, TARIHSAAT. Android limits vehicle GPS requests to 12 distinct vehicles, web to eight. Stop IDs may be short. Restricted access values are excluded.

### Kentkart — Kocaeli (3), Antalya (8), 2001–2019

Source: KentClient.java, NetworkCatalog.java

| Method | URL / path | Data |
|---|---|---|
| GET | `https://service.kentkart.com/rl1/api/v2.0/city` | Region directory |
| GET | `https://service.kentkart.com/rl1/api/trip/search?keyword={q}&region={region}&authType=4` | Line and stop search |
| GET | `https://service.kentkart.com/rl1/api/bus/closest?busStopId={stop}&region={region}&authType=4` | Stop vehicles |
| GET | `https://service.kentkart.com/rl1/api/v2.0/route/info?displayRouteCode={line}&direction=0&resultType=111111&shapeId=&busStopId=&region={region}&authType=4` | Route |
| GET | `https://service.kentkart.com/rl1/api/stop/closest?lat={lat}&lng={lon}&region={region}&authType=4` | Nearby stops |
| GET | `https://service.kentkart.com/rl1/web/nearest/bus` | Antalya alternate web data path (restricted) |
| GET | `https://service.kentkart.com/rl1/web/pathInfo` | Antalya alternate geometry (restricted) |

Kocaeli region=004; Antalya=026. Other regions are resolved by matching names in the provider directory, not by using Transit TR city IDs. Ambiguous matches fail. routeList, stopList, pathList, pointList and busStopList are used. Antalya web paths have additional authorization/version requirements; no emulation instructions are provided. Route may be limited to the first pathList variant.

### ASİS — Aydın (7), 1000-series

Source: AsisCityClient.java, CityRegistry.java

| Method | URL / path | Data |
|---|---|---|
| GET | `https://webservice.akillibiletim.com/AbysCoreApiv2/Avl/Get/StationApproachingVehicles?StationId={stop}` | Stop arrivals (restricted) |
| POST | `https://webservice.akillibiletim.com/AbysCoreApiv2/StationRemainingTime` | stopId — ETA fallback (restricted) |
| POST | `https://webservice.akillibiletim.com/AbysCoreApiv2/RealTimeData` | Fleet GPS (restricted) |
| GET | `https://webservice.akillibiletim.com/AbysCoreApiv2/Avl/Get/RouteByRouteId?RouteIds={routeId}` | Route variants, geometry (restricted) |
| GET | `https://webservice.akillibiletim.com/AbysCoreApiv2/Avl/Get/RouteVariantStations?RouteVariantId={variantId}` | Ordered stops (restricted) |

Operator code is CityRegistry.asisCode, listed below. Aydın uses operator code 9 despite city ID 7. Bundled city-catalog-{city}.dbz; display code, originalCode, routeCode and variant ID are distinct. Result.Route or Result arrays, RouteVariants/Geom and routeVariantStops are used. Calls require authorized context; hidden/legacy entries are not active support claims. Iğdır is registered, but access/catalogue/ETA availability is unverified.

### Bursa — BursaKart / BURULAŞ (9)

Source: BursaClient.java

| Method | URL / path | Data |
|---|---|---|
| POST | `https://bursakartcoreapi.abys-web.com/alm/get/searchrouteandstations` | Line and stop search (restricted) |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/nearstations?latitude={lat}&longitude={lon}&radius=2000&count=50` | Nearby stops (restricted) |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/stationbyid?StationId={stop}` | Stop info (restricted) |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/smartstationinfo?StopId={stop}` | Stop arrivals (restricted) |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/routevehiclelocations?RouteNo={routeNo}` | Fleet locations (restricted) |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/routecoordinate?routeNo={routeNo}` | Geometry (restricted) |
| GET | `https://bursakartcoreapi.abys-web.com/alm/get/routestations?RouteNo={routeNo}` | Ordered stops (restricted) |

Display routeCode differs from numeric routeNo. result, stations, routeCoordinates and arrival fields including licencePlate, vehicleLat/vehicleLng, realTime are used. Fleet and stop arrivals remain distinct. Authorized access is required; credential values are omitted.

### Kayseri (10)

Source: GtfsRealtime.java, TransitActivity.java; tools/kayseri_catalog.py

| Method | URL / path | Data |
|---|---|---|
| GET | `https://www.kayseriulasim.com/hatlar/otobus` | Official route directory, catalogue audit |
| GET | `{authorized-gtfs-rt-https-url}` | User-configured GTFS-RT |

No fixed verified Kayseri live API is present in the source. Tracking is unavailable unless a valid authorized HTTPS feed is configured. GTFS-RT protobuf feed must match relevant GTFS stop/route IDs. Official HTML catalogue audit is not live vehicle data.

## 3. Complete city/operator registry

Every row records the Transit TR city parameter, upstream family and region/operator identifier. Dynamic Kentkart region numbers are not guessed. ASIS operator code selects the shared endpoint family; no invented per-city upstream URLs. Each first-party live route is shown for reference, not as a guarantee of support or current arrivals.

| ID | City/operator | API family | Upstream region/operator | Picker | Transit TR live path |
|---:|---|---|---|---|---|
| 0 | Ankara | ego | — | listed | `/api/v2/live?city=0&stop={stop}` |
| 1 | İstanbul | iett | — | listed | `/api/v2/live?city=1&stop={stop}` |
| 2 | İzmir | eshot | — | listed | `/api/v2/live?city=2&stop={stop}` |
| 6 | Konya | atus | — | listed | `/api/v2/live?city=6&stop={stop}` |
| 3 | Kocaeli | kent | 004 | listed | `/api/v2/live?city=3&stop={stop}` |
| 7 | Aydın | asis | 9 | listed | `/api/v2/live?city=7&stop={stop}` |
| 8 | Antalya | kent | 026 | listed | `/api/v2/live?city=8&stop={stop}` |
| 9 | Bursa | bursa | — | listed | `/api/v2/live?city=9&stop={stop}` |
| 10 | Kayseri | kayseri-public | — | listed | `/api/v2/live?city=10&stop={stop}` |
| 2001 | Adana | kent-public | dynamic | listed | `/api/v2/live?city=2001&stop={stop}` |
| 2002 | Alanya | kent-public | dynamic | listed | `/api/v2/live?city=2002&stop={stop}` |
| 2003 | Alaplı | kent-public | dynamic | listed | `/api/v2/live?city=2003&stop={stop}` |
| 2004 | Burdur | kent-public | dynamic | listed | `/api/v2/live?city=2004&stop={stop}` |
| 2005 | Çanakkale | kent-public | dynamic | listed | `/api/v2/live?city=2005&stop={stop}` |
| 2006 | Düzce | kent-public | dynamic | listed | `/api/v2/live?city=2006&stop={stop}` |
| 2007 | Edirne | kent-public | dynamic | listed | `/api/v2/live?city=2007&stop={stop}` |
| 2008 | Ereğli (Zonguldak) | kent-public | dynamic | listed | `/api/v2/live?city=2008&stop={stop}` |
| 2009 | Isparta | kent-public | dynamic | listed | `/api/v2/live?city=2009&stop={stop}` |
| 2010 | Kırklareli | kent-public | dynamic | listed | `/api/v2/live?city=2010&stop={stop}` |
| 2011 | Lüleburgaz | kent-public | dynamic | listed | `/api/v2/live?city=2011&stop={stop}` |
| 2012 | Mardin | kent-public | dynamic | listed | `/api/v2/live?city=2012&stop={stop}` |
| 2013 | Muğla | kent-public | dynamic | listed | `/api/v2/live?city=2013&stop={stop}` |
| 2014 | Niğde | kent-public | dynamic | listed | `/api/v2/live?city=2014&stop={stop}` |
| 2015 | Ordu | kent-public | dynamic | listed | `/api/v2/live?city=2015&stop={stop}` |
| 2016 | Osmaniye | kent-public | dynamic | listed | `/api/v2/live?city=2016&stop={stop}` |
| 2017 | Safranbolu | kent-public | dynamic | listed | `/api/v2/live?city=2017&stop={stop}` |
| 2018 | Sivas | kent-public | dynamic | listed | `/api/v2/live?city=2018&stop={stop}` |
| 2019 | Yozgat | kent-public | dynamic | listed | `/api/v2/live?city=2019&stop={stop}` |
| 1002 | Adıyaman | asis | 2 | listed | `/api/v2/live?city=1002&stop={stop}` |
| 1203 | Afyon | asis | 203 | hidden/legacy | `/api/v2/live?city=1203&stop={stop}` |
| 1152 | Afyon-Çobanlar | asis | 152 | hidden/legacy | `/api/v2/live?city=1152&stop={stop}` |
| 1154 | Afyon-İscehisar | asis | 154 | hidden/legacy | `/api/v2/live?city=1154&stop={stop}` |
| 1004 | Ağrı | asis | 4 | listed | `/api/v2/live?city=1004&stop={stop}` |
| 1172 | Ağrı - Doğubeyazıt | asis | 172 | hidden/legacy | `/api/v2/live?city=1172&stop={stop}` |
| 1173 | Ağrı-Patnos | asis | 173 | hidden/legacy | `/api/v2/live?city=1173&stop={stop}` |
| 1141 | Ankara - Teiaş | asis | 141 | listed | `/api/v2/live?city=1141&stop={stop}` |
| 1010 | Balıkesir | asis | 10 | listed | `/api/v2/live?city=1010&stop={stop}` |
| 1074 | Bartın | asis | 74 | hidden/legacy | `/api/v2/live?city=1074&stop={stop}` |
| 1072 | Batman | asis | 72 | listed | `/api/v2/live?city=1072&stop={stop}` |
| 1188 | Batman Beşiri | asis | 188 | hidden/legacy | `/api/v2/live?city=1188&stop={stop}` |
| 1175 | Bayburt Belediyesi | asis | 175 | listed | `/api/v2/live?city=1175&stop={stop}` |
| 1012 | Bingöl | asis | 12 | hidden/legacy | `/api/v2/live?city=1012&stop={stop}` |
| 1192 | Cizre Koop. | asis | 192 | hidden/legacy | `/api/v2/live?city=1192&stop={stop}` |
| 1105 | Çanakkkale - Umurbey | asis | 105 | hidden/legacy | `/api/v2/live?city=1105&stop={stop}` |
| 1019 | Çorum | asis | 19 | listed | `/api/v2/live?city=1019&stop={stop}` |
| 1020 | Denizli | asis | 20 | listed | `/api/v2/live?city=1020&stop={stop}` |
| 1021 | Diyarbakır | asis | 21 | listed | `/api/v2/live?city=1021&stop={stop}` |
| 1023 | Elazığ | asis | 23 | listed | `/api/v2/live?city=1023&stop={stop}` |
| 1024 | Erzincan | asis | 24 | listed | `/api/v2/live?city=1024&stop={stop}` |
| 1113 | Gölhisar | asis | 113 | hidden/legacy | `/api/v2/live?city=1113&stop={stop}` |
| 1029 | Gümüşhane | asis | 29 | hidden/legacy | `/api/v2/live?city=1029&stop={stop}` |
| 1129 | Gümüşhane-ÖHO | asis | 129 | hidden/legacy | `/api/v2/live?city=1129&stop={stop}` |
| 1030 | Hakkari | asis | 30 | listed | `/api/v2/live?city=1030&stop={stop}` |
| 1031 | Hatay | asis | 31 | listed | `/api/v2/live?city=1031&stop={stop}` |
| 1076 | Iğdır | asis | 76 | listed | `/api/v2/live?city=1076&stop={stop}` |
| 1078 | Karabük | asis | 78 | listed | `/api/v2/live?city=1078&stop={stop}` |
| 1070 | Karaman | asis | 70 | hidden/legacy | `/api/v2/live?city=1070&stop={stop}` |
| 1037 | Kastamonu | asis | 37 | listed | `/api/v2/live?city=1037&stop={stop}` |
| 1071 | Kırıkkale | asis | 71 | listed | `/api/v2/live?city=1071&stop={stop}` |
| 1040 | Kırşehir | asis | 40 | hidden/legacy | `/api/v2/live?city=1040&stop={stop}` |
| 1043 | Kütahya | asis | 43 | listed | `/api/v2/live?city=1043&stop={stop}` |
| 1044 | Malatya | asis | 44 | listed | `/api/v2/live?city=1044&stop={stop}` |
| 1140 | Malatya-Akçadağ | asis | 140 | hidden/legacy | `/api/v2/live?city=1140&stop={stop}` |
| 1171 | Muş - S.S.51 Koop. | asis | 171 | listed | `/api/v2/live?city=1171&stop={stop}` |
| 1049 | Muş - S.S.55 Koop. | asis | 49 | hidden/legacy | `/api/v2/live?city=1049&stop={stop}` |
| 1191 | Nijerya - Uyo | asis | 191 | hidden/legacy | `/api/v2/live?city=1191&stop={stop}` |
| 1054 | Sakarya | asis | 54 | listed | `/api/v2/live?city=1054&stop={stop}` |
| 1055 | Samsun | asis | 55 | listed | `/api/v2/live?city=1055&stop={stop}` |
| 1056 | Siirt | asis | 56 | hidden/legacy | `/api/v2/live?city=1056&stop={stop}` |
| 1143 | Silopi | asis | 143 | hidden/legacy | `/api/v2/live?city=1143&stop={stop}` |
| 1132 | Sivas-Divriği | asis | 132 | hidden/legacy | `/api/v2/live?city=1132&stop={stop}` |
| 1063 | Şanlıurfa | asis | 63 | listed | `/api/v2/live?city=1063&stop={stop}` |
| 1073 | Şırnak | asis | 73 | listed | `/api/v2/live?city=1073&stop={stop}` |
| 1153 | Şırnak - Cizre | asis | 153 | hidden/legacy | `/api/v2/live?city=1153&stop={stop}` |
| 1106 | Tekirdağ | asis | 106 | listed | `/api/v2/live?city=1106&stop={stop}` |
| 1061 | Trabzon | asis | 61 | listed | `/api/v2/live?city=1061&stop={stop}` |
| 1062 | Tunceli | asis | 62 | hidden/legacy | `/api/v2/live?city=1062&stop={stop}` |
| 1110 | Turhal | asis | 110 | hidden/legacy | `/api/v2/live?city=1110&stop={stop}` |
| 1107 | Üzümören | asis | 107 | hidden/legacy | `/api/v2/live?city=1107&stop={stop}` |
| 1065 | Van | asis | 65 | listed | `/api/v2/live?city=1065&stop={stop}` |
| 1077 | Yalova | asis | 77 | listed | `/api/v2/live?city=1077&stop={stop}` |
| 1150 | Yalova - Subaşı | asis | 150 | listed | `/api/v2/live?city=1150&stop={stop}` |
| 1174 | Yalova - Taşköprü | asis | 174 | listed | `/api/v2/live?city=1174&stop={stop}` |
| 1157 | Yalova - Tavşanlı | asis | 157 | listed | `/api/v2/live?city=1157&stop={stop}` |
| 1133 | Yalova-Çınarcık | asis | 133 | hidden/legacy | `/api/v2/live?city=1133&stop={stop}` |
| 1104 | Zile | asis | 104 | listed | `/api/v2/live?city=1104&stop={stop}` |
| 1170 | Zonguldak-Kilimli | asis | 170 | hidden/legacy | `/api/v2/live?city=1170&stop={stop}` |

## 4. Catalogue, validation and troubleshooting

Android CityCatalogOTA uses `data/catalog-ota/` in the repository via GitHub Contents API and raw HTTPS, selected-city packages with private `catalog-ota-{city}.gz`. 1 MiB compressed and 4 MiB expanded limits. Web manifest/offline paths are above. Local fallback may remain when a package is missing. Full stop/line/direction coverage across all cities is unverified.

Check city ID → catalogue stopId → display line/actual route ID → direction/variant → source timestamp → ETA semantics → error/empty list. JourneyData.Vehicle etaSeconds is seconds, observedAt Unix ms, lat/lon degrees, unknown -1/NaN. GPS alone is not ETA; do not label timetable live. 401/403 require checking authorization, 429 requires backoff, 5xx indicates upstream failure and bounded retry. Do not log credentials, tokens, private headers or raw personal coordinates.

Sources: [CityRegistry](../android-legacy/src/org/transittr/CityRegistry.java), [TrackingClient](../android-legacy/src/org/transittr/TrackingClient.java), [NetworkCatalog](../android-legacy/src/org/transittr/NetworkCatalog.java), [web transport](../web-service/transport.mjs), [web journeys](../web-service/journeys.mjs), [Sources](SOURCES-v1.md), [historical ASIS status](ASIS-CITIES-v140.md), [source permission review](../legal/README.md).

## 5. Android v2.4.0 direct source access

Android phone, Wear and TV share native Java adapters. EGO, ESHOT, ATUS, Kentkart, ASIS and BursaKart requests go to their provider services. IETT uses official SOAP fleet data and the existing third-party Otobüsüm Anlık stop ETA and route service; this remains until an authorized municipal equivalent is verified. Android does not hardcode the Transit TR Vercel API. Kayseri requires a configured authorized GTFS-RT source. GitHub catalogue updates, OpenStreetMap, walking and weather services are independent. Web/PWA and existing iOS/Windows clients may still use their separate HTTP API. `tests/android_direct_sources_test.py` checks hardcoded proxy addresses and adapter wiring in production Android source; it does not test live networks.

## 6. Web v2.4.0 direct provider layer

The same-origin Vercel `/api/v2/[route]` function now invokes `handleRequest` in `web-service/server.mjs` and existing `transport.mjs` adapters directly; forwarding to a second deployment and the bypass-secret dependency are removed. Browsers retain the same-origin API contract; server-side requests avoid exposing credentials and cross-origin restrictions. `vercel.json` publishes only `web/` static output and includes provider data in the private function bundle. GET health: transport=direct-provider, runtime=serverless/standalone. Bulk EGO schedule synchronization is disabled in serverless mode; single-line refresh and standalone persistent Node bulk synchronization remain. The existing IETT third-party source, web city coverage and provider permission status are unchanged. Live upstream and deployment verification remain separate.
