"""Regression check: production Android clients must not hardcode a Transit TR Vercel proxy.
This is a source check, not a packet capture or a provider availability test.
"""
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]
BASE = ROOT / "android-legacy" / "src" / "org" / "transittr"
VARIANTS = ("android-legacy", "android-modern", "android-wear", "android-tv")


class DirectSourcesTest(unittest.TestCase):
    def test_no_hardcoded_vercel_transport(self):
        offenders = []
        for variant in VARIANTS:
            for file in (ROOT / variant).rglob("*"):
                if not file.is_file() or file.suffix not in (".java", ".xml", ".json", ".properties"):
                    continue
                if re.search(r"(?i)(?:vercel\.app|vercel\.sh|/api/v2/live\b|/api/v2/journey\b|/api/v2/catalog\b)", file.read_text(encoding="utf-8")):
                    offenders.append(str(file.relative_to(ROOT)))
        self.assertEqual(offenders, [], "Hardcoded proxy dependency in production Android sources")

    def test_native_tracking_dispatch(self):
        source = (BASE / "TrackingClient.java").read_text(encoding="utf-8")
        for adapter in ("EgoMobile.fetch", "EgoRealtime.query", "IettClient.query",
                        "EshotClient.query", "KentClient.query", "BursaClient.query",
                        "AsisCityClient.forCity", "KonyaClient.query"):
            self.assertIn(adapter, source)
        self.assertIn("GtfsRealtime.endpoint", (BASE / "TransitActivity.java").read_text(encoding="utf-8"))

    def test_provider_hosts_present(self):
        expected = {
            "EgoMobile.java": "egocptsrvand.ego.gov.tr",
            "EgoRealtime.java": "egocptngapi.ego.gov.tr",
            "IettClient.java": "api.ibb.gov.tr",
            "EshotClient.java": "appapi.eshot.gov.tr",
            "KentClient.java": "service.kentkart.com",
            "BursaClient.java": "bursakartcoreapi.abys-web.com",
            "AsisCityClient.java": "webservice.akillibiletim.com",
            "KonyaClient.java": "atus-api.konya.bel.tr",
        }
        for filename, host in expected.items():
            self.assertIn(host, (BASE / filename).read_text(encoding="utf-8"), filename)


if __name__ == "__main__":
    unittest.main()
