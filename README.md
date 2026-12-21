# Düdük

> **Status: archived — no longer maintained.** (2026-12-19)
> Proje rafa kaldırıldı; geliştirme ve sunucu desteği yok. Kod olduğu gibi bırakıldı.

**Ankara'daki basketbol hakemleri için atama, fikstür, puan durumu ve ücret takibi yapan Android uygulaması.**
*An Android app for basketball referees in Ankara: assignments, fixtures, standings and match fees in one place.*

Ankara'da bir hakemin görev bilgisi üç ayrı sistemde duruyor: atamalar assignr'da, fikstür ve skorlar ankarabasket.org.tr'de, resmî puan durumu TBF'de. Bu sistemlerin hiçbiri aynı maç numarasını kullanmıyor. Düdük üçünü birleştirir. Hakem adını bir kez girersin; uygulama senin maçlarını bulur, skorları ve puan durumunu yanına koyar, sezon boyunca kaç maça çıktığını ve ne kadar kazandığını hesaplar.

Ben TBF lisanslı bir hakemim; uygulamayı önce kendi ihtiyacım için tasarladım. Kod AI kodlama ajanlarıyla (Claude Code, Codex, Gemini) yazıldı; tasarımı, testi ve günlük kullanımı bana ait.

## Özellikler

- **Maçlarım:** Haftalık atamalar, salon, saat, birlikte görev yaptığın hakemler. Sıradaki maç için ana ekran widget'ı.
- **Bildirimler:** Yeni atama, değişen ya da kaldırılan görev, maç günü sabah hatırlatması, sessiz saatler.
- **Fikstür ve puan durumu:** Ankara'daki tüm ligler, hafta seçici, skorlar, favori ligler; TBF'deki diğer ligler.
- **İstatistik ve kazanç:** Lig, ay ve salon dağılımı; 1./2./3. hakem sayıları; düzenlenebilir ücret tablosuyla aylık ve sezonluk kazanç raporu.
- **Hakem ve takım profilleri:** Takım analizleri, birlikte en çok görev yapılan hakemler, maç notları ve maç sonu raporu.
- **Toleranslı ad eşleştirme:** Kaynaklardaki Türkçe karakter, yazım ve soyad farklılıklarına rağmen doğru kişiyi bulur.
- **Paylaşım kartı:** Görev ve istatistikleri görsel kart olarak paylaşma.
- **Kural başvurusu:** FIBA/TBF kurallarına hızlı erişim.

## Mimari

```
assignr ─────────┐
ankarabasket ────┼──► server/ (Python, Docker) ──► /v1/... ──► Android uygulaması
TBF WebAPI ──────┘     arşiv + istatistik            (isteğe bağlı)    (doğrudan da çekebilir)
```

- **Android:** Kotlin, Jetpack Compose, WorkManager (arka plan senkronizasyonu), DataStore, Glance (widget), kotlinx.serialization. minSdk 26, targetSdk 37.
- **Arka uç (`server/`):** Bağımlılıksız Python HTTP servisi. Kaynakları düzenli çeker, kalıcı bir arşiv tutar, istatistiği hesaplar. Docker ile çalışır; isteğe bağlı API anahtarıyla korunur. Ayrıntı: [server/README.md](server/README.md).
- **Testler:** 36 birim test dosyası. Testler ağa çıkmaz; `docs/samples/` altındaki kaydedilmiş yanıtlarla çalışır.

## Derleme

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

JDK 17 ve Android SDK 37 gerekir. Ayrıntı: [BUILD.md](BUILD.md).

## Bu depo hakkında

- Bu, uygulamanın **vitrin sürümüdür** (v0.4.1). Geliştirme özel bir depoda sürüyor.
- **Gizlilik:** `docs/samples/` altındaki örnek yanıtlarda hakem ve masa görevlisi adları `HAKEM 001` gibi takma adlarla değiştirildi. Kişi listeleri, ücret belgeleri ve sunucu adresleri çıkarıldı. Uygulamadaki varsayılan sunucu adresleri örnek adreslerdir (`example.com`).
- **Nasıl geliştirildi:** Düdük'ü yapay zekâ kodlama araçlarıyla (Claude Code, Codex, Gemini) birlikte geliştirdim. Ne yapılacağına, veri kaynaklarının nasıl birleşeceğine ve sunucunun işletimine ben karar verdim; kodu bu araçlarla birlikte yazıp test ettim.
- Uygulama assignr, ankarabasket.org.tr ya da TBF ile bağlantılı değildir; yalnız herkese açık sayfaları ve uçları okur.
