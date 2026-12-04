EGO mobile API integration adapted from byigitt/egomac
https://github.com/byigitt/egomac

MIT License

Copyright (c) 2026 Barış Cem Bayburtlu (@byigitt)

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

---

## Transit AI local inference

Transit AI's native inference bridge is adapted from llama.cpp's official Android example and built from ggml-org/llama.cpp commit `66f43d51f11f5e5300e3195a4e96add8fd359e2e`. The upstream MIT license is included at `android-native/LLAMA-CPP-LICENSE`. The Android 12+ APK includes its compiled runtime libraries; model weights are not bundled.

The optional model is Yedikule 1.4 Q4_K_M by Ahmet Karakuş / Marul AI (2026), downloaded only after the user chooses “Transit AI modelini indir”. Model source and binding license: https://huggingface.co/MarulAI/Yedikule-1.4-GGUF . Yedikule Model Lisansı 2.0 limits use to non-commercial use without written permission, requires attribution, and requires derivatives to retain Yedikule in their name and the same license. The in-app download notice links to these conditions and requires acceptance before download.

---

This project is an unofficial third-party tool. It is not affiliated with,
endorsed by, or connected to Ankara Büyükşehir Belediyesi or EGO Genel
Müdürlüğü. Municipality, operator, application names and logos belong to their respective
rights holders. Provider names identify data sources and do not imply endorsement
or an automatic right to use a mark or logo. No general trademark permission
under Turkish law is asserted by this notice.

Bus stop coordinate / name data ships from OpenStreetMap (© OpenStreetMap
contributors), licensed under the Open Database License (ODbL).


TLS compatibility: Bouncy Castle 1.86 (bcprov/bctls/bcutil jdk15to18), relocated to org.transittr.bc. Full license: android-legacy/libs/BOUNCY-CASTLE-LICENSE.txt.
Ankara stop-name snapshot: OpenStreetMap contributors, ODbL, distributed by egomac under its attribution. Coordinates are not present in that snapshot.

Google Material Icons: map icon, Copyright Google, Apache License 2.0 (see LICENSE). Source: https://github.com/google/material-design-icons/blob/master/src/maps/map/materialicons/24px.svg . The SVG path is rendered with Android Canvas for API 8 compatibility.

Rail station-network snapshot: Ankara M1–M4/Ankaray and Istanbul M11 use OpenStreetMap-derived factual records published by kacdurak.com, © OpenStreetMap contributors, ODbL 1.0 (https://opendatacommons.org/licenses/odbl/1-0/). Metadata and source data accompany the app; see data/raw/rail-networks-v1.json and docs/SOURCES-v1.md. Other Istanbul rail records retain the IBB Open Data License referenced in docs/SOURCES-v05.md. Code licensing does not relicense database rights.


## Otobüsüm Anlık API integration

Native adaptation of public API contracts and direction/vehicle matching from the user-supplied otobusum-anlik-main.zip. No React Native runtime, copied map styles, bundled fonts, OAuth keys or embedded service passwords are used. The following license applies to adapted code, separately from service data rights:

MIT License

Copyright (c) 2025 metkm

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.


## 1.1.0 durak ve rota verileri
Ankara koordinatları: OpenStreetMap contributors, ODbL; 7 Kasım 2026 Ankara il sınırı içindeki `highway=bus_stop` + `ref` sorgusu. Ham yanıt `data/raw/ankara-osm-20261107.json` içindedir. EGO saatleri, adlar ve sıralar ego.gov.tr sitesindeki yayımlanmış hizmet bilgileridir; ayrı bir açık veri lisansı belirtilmemiştir.
İzmir ESHOT: `eshot-otobus-duraklari.csv`, `eshot-otobus-hat-listesi.csv`, `otobus-hat-guzergahlari.csv`; 7 Kasım 2026 indirmesi. Kaynak: https://acikveri.bizizmir.com/tr/dataset/otobus-hat-guzergahlari . İzmir Büyükşehir Belediyesi Açık Veri Lisansı: https://acikveri.bizizmir.com/tr/license . Veriler uygulamaya dönüştürülmüş, koordinat hassasiyeti artırılmamıştır. Lisans kodun Apache-2.0 lisansından ayrıdır.


## Ek Material gezinme ikonları (1.2.0)
Google Material Icons `subway`, `menu_book`, `settings`; Apache-2.0. Resmî SVG geometrileri Android 2.2 uyumlu Canvas Path komutlarına dönüştürülmüştür. SVG kopyaları `docs/icons` içindedir.
Kaynaklar: https://github.com/google/material-design-icons/tree/master/src/maps/subway , https://github.com/google/material-design-icons/tree/master/src/maps/menu_book , https://github.com/google/material-design-icons/tree/master/src/action/settings .

Material directions_bus icon: https://github.com/google/material-design-icons/blob/master/src/maps/directions_bus/materialicons/24px.svg — Apache-2.0; Canvas path conversion in TransitNavDrawable.

## Public distribution review — 2026-11-10

Code licenses do not grant permission to access provider systems or redistribute
provider databases, credentials, app-session identities, signatures, names or
logos. Reverse-engineered protocol compatibility is not an authorization record.
The supplied APKs and extracted binaries are not licensed as Transit TR code.
Existing MIT/Apache notices cover their identified code contributions only.
Open-data license scope must be checked per dataset; a portal license does not
automatically cover the provider mobile-app API. See legal/README.md and
docs/LEGAL-REVIEW-2026-11-10.md. No public release has been approved by this notice.

Additional public CA trust anchors: ISRG Root X1/X2, DigiCert Global Root G2, GlobalSign Root CA-R3, GTS Root R4 and USERTrust RSA Certification Authority; issuer sources and SHA-256 certificate fingerprints are recorded in android-legacy/assets/trust-roots/README.txt. These trust anchors do not authorize provider API access.

Independent forks and modified distributions are not endorsed. Responsibility is limited only to the extent permitted by mandatory law; see docs/TERMS-TR.md. Code license rights remain unchanged.
