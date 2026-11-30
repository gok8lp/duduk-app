"""Sunucu ad eşleştirmesi testleri: python3 -m unittest server/test_ad_eslestirme.py (depo kökünden)."""
import importlib.util
import pathlib
import unittest

_spec = importlib.util.spec_from_file_location("duduk_app", pathlib.Path(__file__).with_name("app.py"))
app = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(app)

BEN = "AHMET GÖKALP GÖKSU"


class AdEslestirmeTest(unittest.TestCase):
    def test_normalizasyon(self):
        self.assertEqual(app.ad_katla("Ahmet Gökalp Göksu"), "AHMET GOKALP GOKSU")
        self.assertTrue(app.ayni_kisi(BEN, "ahmet gokalp göksu"))

    def test_aksu_alternatifsiz_eslesir(self):
        self.assertTrue(app.ayni_kisi(BEN, "AHMET GÖKALP AKSU", []))

    def test_farkli_kisiler(self):
        for ad in ["MEHMET GÖKALP GÖKSU", "AHMET GÖKHAN GÖKSU", "AHMET GÖKALP AKSOY", "AHMET GÖKSU", ""]:
            self.assertFalse(app.ayni_kisi(BEN, ad, []), ad)

    def test_istatistik_aksu_kaydini_sayar(self):
        arsiv = {"maclar": {
            "a": {"hakemler": ["BAŞ HAKEM", "AHMET GÖKALP AKSU", ""], "date": "2026-11-13", "league": "U 16"},
            "b": {"hakemler": [BEN, "BAŞ HAKEM", ""], "date": "2026-11-14", "league": "U 16"},
        }}
        ist = app.istatistik_hesapla(arsiv, BEN)
        self.assertEqual(ist["toplamHakemMaci"], 2)
        self.assertEqual(ist["birinciHakemMaci"], 1)
        self.assertEqual(ist["ikinciHakemMaci"], 1)
        self.assertEqual(ist["enSikPartnerler"], [{"hakemAdi": "BAŞ HAKEM", "birlikteMacSayisi": 2}])


if __name__ == "__main__":
    unittest.main()
