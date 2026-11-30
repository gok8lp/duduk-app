#!/usr/bin/env python3
"""
Düdük Sunucu Arka Ucu (Docker servisi — güvenlik sertleştirmeli).
- assignr, ankarabasket ana sayfası (`days` RSC flight) ve TBF API verilerini nezaket sınırı
  (host başına >= 0.8 sn aralık) ile düzenli çeker, hiçbir kaydı silmeden `data/arsiv.json` içine birleştirir.
- Hakem ve kişisel istatistikleri hesaplar.
- Güvenlik önlemleri:
  - Yalnız GET metoduna ve beyaz listedeki `/v1/...` uçlarına izin verir.
  - Sorgu parametreleri (`activityId`, `week`, `season`) sıkı biçimde doğrulanır (path traversal / injection imkansız).
  - İstemci IP'si başına hız sınırı (dakikada en çok 60 istek) uygular.
  - Güvenlik başlıkları (`X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`) ekler.
  - `DUDUK_API_KEY` ortam değişkeni tanımlıysa `Authorization: Bearer <key>` zorunlu tutar (sabit zamanlı karşılaştırma).
"""

from __future__ import annotations

import collections
import datetime as dt
import hmac
import json
import os
import re
import threading
import time
import urllib.parse
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

VERI_KLASORU = Path(os.environ.get("DUDUK_DATA_DIR", "/data"))
PORT = int(os.environ.get("DUDUK_PORT", "18420"))
API_ANAHTARI = os.environ.get("DUDUK_API_KEY", "").strip()
VARSAYILAN_HAKEM = os.environ.get("DUDUK_REFEREE", "AHMET GÖKALP GÖKSU").strip()
# Kaynaklarda adın hatalı girildiği bilinen yazımlar (virgülle ayrılmış); bunlar da kullanıcı sayılır.
HAKEM_ALTERNATIFLERI = [
    a.strip()
    for a in os.environ.get("DUDUK_REFEREE_ALIASES", "AHMET GÖKALP AKSU").split(",")
    if a.strip()
]
CEKIM_ARALIGI_SN = int(os.environ.get("DUDUK_POLL_SECONDS", "1800"))  # 30 dakika
KULLANICI_AJANI = "DudukServer/0.1 (+https://github.com/gok8lp/duduk)"

ASSIGNR_TABAN = "https://assignr.immensus.io"
ANKARABASKET_TABAN = "https://www.ankarabasket.org.tr"
TBF_TABAN = "https://miniappapi.tbf.org.tr/webapi-service"

_son_istek_zamani: dict[str, float] = {}
_istek_kilidi = threading.Lock()
_arsiv_kilidi = threading.Lock()

# İstemci hız sınırı (IP başına dakikada en çok 60 istek)
_istemci_pencere: dict[str, collections.deque[float]] = collections.defaultdict(collections.deque)
_istemci_kilidi = threading.Lock()
ISTEMCI_DAKIKA_SINIRI = 60

IZINLI_FAALIYETLER = {
    22320, 22321, 22322, 22323, 22324, 22325, 22326, 22327,
    22328, 22329, 22330, 22331, 22332, 22333, 22334, 22335,
    22336, 22337, 23542, 23543,
}


def istemci_hiz_kontrol(ip: str) -> bool:
    simdi = time.monotonic()
    with _istemci_kilidi:
        kuyruk = _istemci_pencere[ip]
        while kuyruk and simdi - kuyruk[0] > 60.0:
            kuyruk.popleft()
        if len(kuyruk) >= ISTEMCI_DAKIKA_SINIRI:
            return False
        kuyruk.append(simdi)
        return True


def nazik_get(url: str, zaman_asimi: int = 25) -> str:
    host = urllib.parse.urlparse(url).netloc
    with _istek_kilidi:
        onceki = _son_istek_zamani.get(host, 0.0)
        bekle = 0.8 - (time.monotonic() - onceki)
        if bekle > 0:
            time.sleep(bekle)
        _son_istek_zamani[host] = time.monotonic()

    istek = urllib.request.Request(url, headers={"User-Agent": KULLANICI_AJANI})
    with urllib.request.urlopen(istek, timeout=zaman_asimi) as yanit:
        return yanit.read(4 * 1024 * 1024).decode("utf-8")


def flight_days_ayristir(html: str) -> list:
    """ankarabasket ana sayfasındaki Next.js RSC flight yükünden `days` dizisini çıkarır."""
    parcalar: list[str] = []
    bas_desen = 'self.__next_f.push([1,"'
    i = html.find(bas_desen)
    while i >= 0:
        tirnak = i + len(bas_desen) - 1
        j = tirnak + 1
        kacis = False
        while j < len(html):
            c = html[j]
            if kacis:
                kacis = False
            elif c == "\\":
                kacis = True
            elif c == '"':
                break
            j += 1
        if j < len(html) and html.startswith("])", j + 1):
            parcalar.append(json.loads(html[tirnak : j + 1]))
        i = html.find(bas_desen, j)

    akis = "".join(parcalar)
    k = akis.find('"days":')
    if k < 0:
        raise ValueError("ankarabasket: days dizisi bulunamadi")
    st = k + len('"days":')
    return json.JSONDecoder().raw_decode(akis, st)[0]


def atomik_json_yaz(dosya: Path, veri: object) -> None:
    dosya.parent.mkdir(parents=True, exist_ok=True)
    gecici = dosya.with_suffix(dosya.suffix + ".tmp")
    gecici.write_text(json.dumps(veri, ensure_ascii=False, indent=1), encoding="utf-8")
    if dosya.exists():
        yedek = dosya.with_suffix(dosya.suffix + ".bak")
        yedek.write_bytes(dosya.read_bytes())
    gecici.replace(dosya)


def json_oku(dosya: Path, varsayilan: object) -> object:
    for aday in (dosya, dosya.with_suffix(dosya.suffix + ".bak")):
        if aday.exists() and aday.stat().st_size > 0:
            try:
                return json.loads(aday.read_text(encoding="utf-8"))
            except Exception:
                continue
    return varsayilan


def anahtar_olustur(match_number: str, date: str, time_str: str) -> str:
    return f"{match_number.strip()}|{date.strip()}|{time_str.strip()}"


def grup_normalle(grup: str | None, lig: str | None = None) -> str | None:
    if not grup:
        return None
    s = re.sub(r"^\s*Grup\s+", "", grup.strip(), flags=re.IGNORECASE).strip()
    if not s or s in ("-", "—"):
        return None
    if lig and s.upper() == lig.strip().upper():
        return None
    return s.upper()


def arsiv_birlestir(arsiv: dict, hakem_listesi: list, masa_listesi: list, ab_gunler: list, simdi_iso: str) -> dict:
    maclar: dict[str, dict] = dict(arsiv.get("maclar") or {})
    haftalar: dict[str, str] = dict(arsiv.get("haftalar") or {})

    hakem_dizin = {anahtar_olustur(x["matchNumber"], x["date"], x.get("time", "")): x for x in hakem_listesi}
    masa_dizin = {anahtar_olustur(x["matchNumber"], x["date"], x.get("time", "")): x for x in masa_listesi}

    for k in set(hakem_dizin) | set(masa_dizin):
        h = hakem_dizin.get(k)
        m = masa_dizin.get(k)
        temel = h or m
        eski = maclar.get(k, {})
        hakemler = (
            [(h.get("referee1") or "").strip(), (h.get("referee2") or "").strip(), (h.get("referee3") or "").strip()]
            if h is not None
            else eski.get("hakemler", [])
        )
        masa = (
            [
                x.strip()
                for x in (
                    m.get("tableOfficial1"),
                    m.get("tableOfficial2"),
                    m.get("tableOfficial3"),
                    m.get("tableOfficial4"),
                )
                if x and x.strip()
            ]
            if m is not None
            else eski.get("masa", [])
        )
        hafta = (temel.get("week") or "").strip()
        if hafta and hafta not in haftalar:
            haftalar[hafta] = simdi_iso

        maclar[k] = {
            "anahtar": k,
            "matchNumber": temel["matchNumber"],
            "matchType": temel.get("matchType", ""),
            "date": temel["date"],
            "time": temel.get("time", ""),
            "hall": temel.get("hall", ""),
            "league": temel.get("league", ""),
            "grup": grup_normalle(temel.get("groupName"), temel.get("league")),
            "week": hafta,
            "teamA": temel.get("teamA", ""),
            "teamB": temel.get("teamB", ""),
            "hakemler": hakemler,
            "masa": masa,
            "ilkGorulme": eski.get("ilkGorulme") or simdi_iso,
            "sonGorulme": simdi_iso,
            "skor": eski.get("skor"),
        }

    numara_tarih: dict[tuple[str, str], list[str]] = collections.defaultdict(list)
    for k, kayit in maclar.items():
        numara_tarih[(kayit["matchNumber"], kayit["date"])].append(k)

    for gun in ab_gunler:
        tarih = gun.get("dateKey", "")
        for m in gun.get("matches") or []:
            kod = m.get("code", "")
            skor_ham = m.get("score")
            skor = (
                {
                    "ev": int(skor_ham["home"]),
                    "deplasman": int(skor_ham["away"]),
                    "hukmen": bool(m.get("forfeit", False)),
                    "kaynak": "ankarabasket",
                    "zaman": simdi_iso,
                }
                if skor_ham is not None
                else None
            )
            adaylar = numara_tarih.get((kod, tarih), [])
            if not adaylar:
                k = anahtar_olustur(kod, tarih, m.get("time", ""))
                maclar[k] = {
                    "anahtar": k,
                    "matchNumber": kod,
                    "matchType": "BÖLGE",
                    "date": tarih,
                    "time": m.get("time", ""),
                    "hall": m.get("venue", ""),
                    "league": m.get("league", ""),
                    "grup": grup_normalle(m.get("group"), m.get("league")),
                    "week": "",
                    "teamA": m.get("home", ""),
                    "teamB": m.get("away", ""),
                    "hakemler": [],
                    "masa": [],
                    "ilkGorulme": simdi_iso,
                    "sonGorulme": simdi_iso,
                    "skor": skor,
                }
            else:
                for k in adaylar:
                    if skor is not None:
                        maclar[k]["skor"] = skor

    return {
        "surum": 1,
        "sonGuncelleme": simdi_iso,
        "haftalar": haftalar,
        "maclar": maclar,
    }


_TR_KATLAMA = str.maketrans({
    "Ç": "C", "Ğ": "G", "İ": "I", "Î": "I", "Ö": "O", "Ş": "S", "Ü": "U", "Û": "U", "Â": "A",
    "ç": "C", "ğ": "G", "ı": "I", "i": "I", "î": "I", "ö": "O", "ş": "S", "ü": "U", "û": "U", "â": "A",
})


def ad_katla(ad: str) -> str:
    """Türkçe harfleri ASCII'ye katlar, büyük harfe çevirir, harf/rakam dışını boşluk yapar (Kotlin AdKarsilastirma.katla)."""
    s = (ad or "").translate(_TR_KATLAMA).upper()
    s = re.sub(r"[^A-Z0-9]+", " ", s)
    return " ".join(s.split())


def _levenshtein(x: str, y: str, sinir: int) -> int:
    if x == y:
        return 0
    if abs(len(x) - len(y)) > sinir:
        return sinir + 1
    onceki = list(range(len(y) + 1))
    for i in range(1, len(x) + 1):
        simdiki = [i] + [0] * len(y)
        for j in range(1, len(y) + 1):
            maliyet = 0 if x[i - 1] == y[j - 1] else 1
            simdiki[j] = min(onceki[j] + 1, simdiki[j - 1] + 1, onceki[j - 1] + maliyet)
        if min(simdiki) > sinir:
            return sinir + 1
        onceki = simdiki
    return onceki[-1]


def _ad_benzer(b: str, a: str) -> bool:
    if b == a:
        return True
    bt, at = b.split(" "), a.split(" ")
    if len(bt) != len(at):
        return False
    izin = 2 if len(bt) >= 3 else 1
    toplam, uygun = 0, True
    for x, y in zip(bt, at):
        if x == y:
            continue
        d = _levenshtein(x, y, 1)
        if d > 1 or min(len(x), len(y)) < 4:
            uygun = False
            break
        toplam += d
    if uygun and toplam <= izin:
        return True
    if len(bt) >= 3 and bt[:-1] == at[:-1]:
        s1, s2 = bt[-1], at[-1]
        if min(len(s1), len(s2)) >= 3 and _levenshtein(s1, s2, 2) <= 2:
            return True
    return False


def ayni_kisi(ben: str, aday: str, alternatifler: list | None = None) -> bool:
    """Toleranslı hakem adı eşleştirmesi; kurallar Kotlin AdKarsilastirma.ayniKisi ile aynıdır."""
    a, b = ad_katla(aday), ad_katla(ben)
    if not a or not b:
        return False
    if _ad_benzer(b, a):
        return True
    alt = HAKEM_ALTERNATIFLERI if alternatifler is None else alternatifler
    return any(ad_katla(t) == a for t in alt if ad_katla(t))


def istatistik_hesapla(arsiv: dict, hakem_adi: str) -> dict:
    hedef = hakem_adi[:80]
    maclar = list((arsiv.get("maclar") or {}).values())
    benim_maclar = []
    lig_sayac: collections.Counter[str] = collections.Counter()
    ay_sayac: collections.Counter[str] = collections.Counter()
    partner_sayac: collections.Counter[str] = collections.Counter()
    pozisyon_sayac: collections.Counter[int] = collections.Counter()

    for m in maclar:
        hakemler = [h.strip() for h in (m.get("hakemler") or []) if h and h.strip()]
        katli = [ad_katla(h) for h in hakemler]
        esit = [i for i, k in enumerate(katli) if k == ad_katla(hedef)]
        benzer = esit or [i for i, h in enumerate(hakemler) if ayni_kisi(hedef, h)]
        if benzer:
            benim_maclar.append(m)
            poz = benzer[0] + 1
            pozisyon_sayac[poz] += 1
            lig = m.get("league") or m.get("matchType") or ""
            if lig:
                lig_sayac[lig] += 1
            ay = (m.get("date") or "")[:7]
            if len(ay) == 7:
                ay_sayac[ay] += 1
            for h in hakemler:
                if not ayni_kisi(hedef, h):
                    partner_sayac[h] += 1

    return {
        "hakemAdi": hakem_adi[:80],
        "toplamArsivMaci": len(maclar),
        "toplamHakemMaci": len(benim_maclar),
        "birinciHakemMaci": pozisyon_sayac[1],
        "ikinciHakemMaci": pozisyon_sayac[2],
        "ucuncuHakemMaci": pozisyon_sayac[3],
        "ligDagilimi": dict(lig_sayac.most_common()),
        "ayDagilimi": dict(sorted(ay_sayac.items())),
        "enSikPartnerler": [{"hakemAdi": k, "birlikteMacSayisi": v} for k, v in partner_sayac.most_common(20)],
    }


def simdi_senkronla(veri_klasoru: Path) -> dict:
    simdi_iso = dt.datetime.now(dt.timezone.utc).isoformat()
    hatalar: list[str] = []
    durum = json_oku(veri_klasoru / "sync-status.json", {})
    guncellemeler = dict(durum.get("kaynakGuncellemeleri") or {})

    hakem_listesi: list = []
    masa_listesi: list = []
    ab_gunler: list = []

    try:
        ham = nazik_get(f"{ASSIGNR_TABAN}/api/public/assignments/recent-weeks")
        hakem_listesi = json.loads(ham)
        atomik_json_yaz(veri_klasoru / "recent-weeks.json", hakem_listesi)
        guncellemeler["hakem"] = simdi_iso
    except Exception as e:
        hatalar.append(f"recent-weeks: {e}")
        hakem_listesi = json_oku(veri_klasoru / "recent-weeks.json", [])

    try:
        ham = nazik_get(f"{ASSIGNR_TABAN}/api/public/assignments/recent-weeks/masa")
        masa_listesi = json.loads(ham)
        atomik_json_yaz(veri_klasoru / "recent-weeks-masa.json", masa_listesi)
        guncellemeler["masa"] = simdi_iso
    except Exception as e:
        hatalar.append(f"recent-weeks-masa: {e}")
        masa_listesi = json_oku(veri_klasoru / "recent-weeks-masa.json", [])

    try:
        ham = nazik_get(f"{ASSIGNR_TABAN}/api/public/venues")
        atomik_json_yaz(veri_klasoru / "venues.json", json.loads(ham))
        guncellemeler["salonlar"] = simdi_iso
    except Exception as e:
        hatalar.append(f"venues: {e}")

    try:
        html = nazik_get(f"{ANKARABASKET_TABAN}/")
        ab_gunler = flight_days_ayristir(html)
        atomik_json_yaz(veri_klasoru / "ankarabasket-days.json", ab_gunler)
        guncellemeler["ankarabasket"] = simdi_iso
    except Exception as e:
        hatalar.append(f"ankarabasket: {e}")
        ab_gunler = json_oku(veri_klasoru / "ankarabasket-days.json", [])

    with _arsiv_kilidi:
        mevcut = json_oku(veri_klasoru / "arsiv.json", {})
        yeni_arsiv = arsiv_birlestir(mevcut, hakem_listesi, masa_listesi, ab_gunler, simdi_iso)
        atomik_json_yaz(veri_klasoru / "arsiv.json", yeni_arsiv)

    rapor = {"zaman": simdi_iso, "hatalar": hatalar, "kaynakGuncellemeleri": guncellemeler, "toplamMac": len(yeni_arsiv.get("maclar", {}))}
    atomik_json_yaz(veri_klasoru / "sync-status.json", rapor)
    return rapor


class DudukIstekIsleyici(BaseHTTPRequestHandler):
    server_version = "DudukServer/0.1"
    sys_version = ""

    def log_message(self, format: str, *args: object) -> None:
        return

    def _istemci_ip(self) -> str:
        cf_ip = self.headers.get("CF-Connecting-IP")
        if cf_ip:
            return cf_ip.strip()
        xff = self.headers.get("X-Forwarded-For")
        if xff:
            return xff.split(",")[0].strip()
        return self.client_address[0]

    def _yetki_kontrol(self) -> bool:
        if not API_ANAHTARI:
            return True
        baslik = self.headers.get("Authorization", "")
        beklenen = f"Bearer {API_ANAHTARI}"
        if hmac.compare_digest(baslik.encode("utf-8"), beklenen.encode("utf-8")):
            return True
        self._json_yanit(401, {"error": "Yetkisiz istek"})
        return False

    def _json_yanit(self, kod: int, veri: object) -> None:
        govde = json.dumps(veri, ensure_ascii=False).encode("utf-8")
        self.send_response(kod)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(govde)))
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("X-Frame-Options", "DENY")
        self.send_header("Referrer-Policy", "no-referrer")
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(govde)

    def do_GET(self) -> None:
        if not istemci_hiz_kontrol(self._istemci_ip()):
            self._json_yanit(429, {"error": "Cok fazla istek"})
            return

        ayristirilmis = urllib.parse.urlparse(self.path)
        yol = ayristirilmis.path
        sorgu = urllib.parse.parse_qs(ayristirilmis.query)

        if yol == "/v1/health":
            durum = json_oku(VERI_KLASORU / "sync-status.json", {})
            arsiv = json_oku(VERI_KLASORU / "arsiv.json", {})
            self._json_yanit(
                200,
                {
                    "status": "ok",
                    "sonGuncelleme": arsiv.get("sonGuncelleme"),
                    "toplamMac": len((arsiv.get("maclar") or {})),
                    "taramaAraligiSn": CEKIM_ARALIGI_SN,
                    "sonTarama": durum.get("zaman"),
                    "kaynakGuncellemeleri": durum.get("kaynakGuncellemeleri", {}),
                    "uyarilar": durum.get("hatalar", []),
                },
            )
            return

        if not self._yetki_kontrol():
            return

        if yol == "/v1/notification-test":
            self._json_yanit(200, {
                "tur": "YENI_ATAMA",
                "baslik": "Düdük · Sunucudan test bildirimi",
                "ayrinti": "Sunucu bağlantısı ve telefon bildirimleri çalışıyor. Bu bir testtir; yeni maç ataması değildir.",
                "zaman": dt.datetime.now(dt.timezone.utc).isoformat(),
            })
        elif yol == "/v1/assignr/recent-weeks":
            self._json_yanit(200, json_oku(VERI_KLASORU / "recent-weeks.json", []))
        elif yol == "/v1/assignr/recent-weeks/masa":
            self._json_yanit(200, json_oku(VERI_KLASORU / "recent-weeks-masa.json", []))
        elif yol == "/v1/assignr/venues":
            self._json_yanit(200, json_oku(VERI_KLASORU / "venues.json", []))
        elif yol == "/v1/ankarabasket/days":
            self._json_yanit(200, json_oku(VERI_KLASORU / "ankarabasket-days.json", []))
        elif yol == "/v1/tbf/standings":
            try:
                fid = int((sorgu.get("activityId") or ["22328"])[0])
            except ValueError:
                self._json_yanit(400, {"error": "Gecersiz activityId"})
                return
            if fid not in IZINLI_FAALIYETLER and not (20000 <= fid <= 30000):
                self._json_yanit(400, {"error": "Izin verilmeyen activityId"})
                return
            dosya = VERI_KLASORU / f"tbf-standings-{fid}.json"
            if not dosya.exists() or time.time() - dosya.stat().st_mtime > 30 * 60:
                try:
                    ham = nazik_get(f"{TBF_TABAN}/api/League/get-standings-table?leagueId={fid}")
                    atomik_json_yaz(dosya, json.loads(ham))
                except Exception:
                    pass
            self._json_yanit(200, json_oku(dosya, {"data": [], "isSuccess": True}))
        elif yol == "/v1/tbf/matches":
            try:
                fid = int((sorgu.get("activityId") or ["22328"])[0])
            except ValueError:
                self._json_yanit(400, {"error": "Gecersiz activityId"})
                return
            if fid not in IZINLI_FAALIYETLER and not (20000 <= fid <= 30000):
                self._json_yanit(400, {"error": "Izin verilmeyen activityId"})
                return
            hafta = (sorgu.get("week") or ["*"])[0]
            if hafta != "*" and not re.fullmatch(r"\d{1,2}", hafta):
                self._json_yanit(400, {"error": "Gecersiz week"})
                return
            anahtar = "all" if hafta == "*" else hafta
            dosya = VERI_KLASORU / f"tbf-matches-{fid}-{anahtar}.json"
            if not dosya.exists() or time.time() - dosya.stat().st_mtime > 30 * 60:
                try:
                    q = urllib.parse.urlencode(
                        {"ActivityId": fid, "Page": 1, "PageSize": -1, "WeekFilter": hafta}
                    )
                    ham = nazik_get(f"{TBF_TABAN}/api/Match/get-all-matches-for-filter?{q}")
                    atomik_json_yaz(dosya, json.loads(ham))
                except Exception:
                    pass
            self._json_yanit(200, json_oku(dosya, {"data": [], "isSuccess": True}))
        elif yol == "/v1/tbf/catalog":
            sezon = (sorgu.get("season") or ["2026-2027"])[0]
            if not re.fullmatch(r"\d{4}-\d{4}", sezon):
                self._json_yanit(400, {"error": "Gecersiz season"})
                return
            dosya = VERI_KLASORU / f"tbf-catalog-{sezon}.json"
            if not dosya.exists() or time.time() - dosya.stat().st_mtime > 24 * 3600:
                try:
                    q = urllib.parse.urlencode(
                        {"CityNameForLocalLeague": "ANKARA", "Season": sezon, "Page": 1, "PageSize": 300}
                    )
                    ham = nazik_get(f"{TBF_TABAN}/api/Altyapilar/filters-results?{q}")
                    atomik_json_yaz(dosya, json.loads(ham))
                except Exception:
                    pass
            self._json_yanit(200, json_oku(dosya, {"data": [], "isSuccess": True}))
        elif yol == "/v1/archive":
            self._json_yanit(200, json_oku(VERI_KLASORU / "arsiv.json", {}))
        elif yol == "/v1/stats":
            hakem = (sorgu.get("referee") or [VARSAYILAN_HAKEM])[0]
            arsiv = json_oku(VERI_KLASORU / "arsiv.json", {})
            self._json_yanit(200, istatistik_hesapla(arsiv, hakem))
        else:
            self._json_yanit(404, {"error": "Bulunamadi", "path": yol})


def _arkaplan_dongusu() -> None:
    while True:
        try:
            simdi_senkronla(VERI_KLASORU)
        except Exception as hata:
            print(f"Senkron basarisiz: {type(hata).__name__}", flush=True)
        time.sleep(CEKIM_ARALIGI_SN)


def main() -> None:
    VERI_KLASORU.mkdir(parents=True, exist_ok=True)
    t = threading.Thread(target=_arkaplan_dongusu, daemon=True)
    t.start()
    sunucu = ThreadingHTTPServer(("0.0.0.0", PORT), DudukIstekIsleyici)
    print(f"Duduk sunucusu 0.0.0.0:{PORT} uzerinde dinliyor (veri: {VERI_KLASORU})", flush=True)
    sunucu.serve_forever()


if __name__ == "__main__":
    main()
