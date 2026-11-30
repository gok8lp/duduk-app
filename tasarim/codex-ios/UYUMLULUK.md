# Düdük tema uyumluluğu ve doğrulama

Tarih: 2026-11-24. Yazan: Codex tema uygulama ajanı. Bu rapor kaynak düzeyindeki denetimi belgeler; Android derlemesi veya cihaz performans ölçümü değildir.

## Değişiklik kapsamı

Yerinde yenilenen dosyalar:

- `kotlin/Color.kt`: katmanlı koyu palet, opak okunabilir ikincil metin, beyaz etiketli mavi/durum dolguları, Material 3 rol eşlemesi.
- `kotlin/Type.kt`: iOS rol hiyerarşisi, sistem sans-serif, sayılarda `fontFeatureSettings = "tnum"`; tarihsel stil adları korunur.
- `kotlin/Dimens.kt`: 4dp boşluk ızgarası, 48dp etkileşim alanı, rafine köşeler ve kontrollü yay parametreleri.
- `kotlin/Theme.kt`: sabit koyu tema ve hafif ripple; fonksiyon parametreleri ve varsayılanları korunur.

Referans `Animasyonlar.kt`, `CamBilesenleri.kt`, `HltvBilesenleri.kt`, `yedek/` dosyaları değiştirilmedi. Yeni kütüphane veya font dosyası eklenmedi. Kotlin importları yalnız `androidx.compose.*`.

## Eski/yeni sembol karşılaştırması

Değişiklik öncesi tam kopyalar `/tmp/duduk-theme-before/{Color,Type,Dimens,Theme}.kt` altındadır. Doğrulama betiği `/tmp/duduk-theme-verify.py`, envanteri `/tmp/duduk-theme-symbols.json` olarak kaydeder. Yeniden çalıştırma:

```bash
python3 /tmp/duduk-theme-verify.py
```

Gerçek sonuç:

```text
OLD 179 NEW 211 MISSING 0 TYPE_OR_SIGNATURE_CHANGED 0 ADDED 32
```

Bu sayı nesne bildirimlerini de kapsar. Betik yorumları ayıklar; nesne kapsamıyla nitelikli isimleri, `val`/`const val`, internal görünürlüğü, açık türleri ve bilinen initializer/alias türlerini karşılaştırır. Yayların `SpringSpec<Float>`, `SpringSpec<Dp>`, `SpringSpec<IntOffset>` dönüşleri korunmuştur. Easing initializer türleri de aynı kalır. `DudukTheme(darkTheme: Boolean = true, dynamicColor: Boolean = false, content: @Composable () -> Unit): Unit` imzası ve Compose/opt-in anotasyonları ayrıca kaynak üzerinden karşılaştırıldı. Önceden typealias veya overload yoktu. Bu statik denetim Kotlin derleyicisi/ABI denetiminin yerine geçmez.

Orijinal SHA-256 değerleri:

| Dosya | SHA-256 |
|---|---|
| Color.kt | `a3881ba737e372bfa2f3832da777d7952d55294e591bcc896d606b269701bf52` |
| Type.kt | `7dacfd456e9f166e996c464614073205ce6be14d1f8da8f480de9d1b2f622fd9` |
| Dimens.kt | `674fef316f5116c806ad384e18df3c284980b5fc0cc6cf26274b677003f704b9` |
| Theme.kt | `57159746548c64031db89d441c2d12c3770c95d61216b22db016e5cda7c3cbcf` |

## Eklenen semboller

Mevcut sembollerin hiçbiri silinmedi veya yeniden adlandırılmadı. Aşağıdaki 32 yeni bildirim eklendi:

| Tam ad | Tür |
|---|---|
| `DudukHltvColors.WinText` | `Color` |
| `DudukHltvColors.LossText` | `Color` |
| `DudukHltvColors.FocusRing` | `Color` |
| `DudukHltvColors.SkeletonBase` | `Color` |
| `DudukHltvColors.SkeletonHighlight` | `Color` |
| `DudukType` | `object` |
| `DudukType.LargeTitle` | `TextStyle` |
| `DudukType.Title1` | `TextStyle` |
| `DudukType.Title2` | `TextStyle` |
| `DudukType.Title3` | `TextStyle` |
| `DudukType.Headline` | `TextStyle` |
| `DudukType.Body` | `TextStyle` |
| `DudukType.Callout` | `TextStyle` |
| `DudukType.Subhead` | `TextStyle` |
| `DudukType.Footnote` | `TextStyle` |
| `DudukType.Caption` | `TextStyle` |
| `DudukType.Caption2` | `TextStyle` |
| `DudukType.Score` | `TextStyle` |
| `DudukMotion` | `object` |
| `DudukMotion.PressDampingRatio` | `Float` |
| `DudukMotion.PressStiffness` | `Float` |
| `DudukMotion.TabDampingRatio` | `Float` |
| `DudukMotion.TabStiffness` | `Float` |
| `DudukMotion.FeedbackDampingRatio` | `Float` |
| `DudukMotion.FeedbackStiffness` | `Float` |
| `DudukMotion.NavigationDampingRatio` | `Float` |
| `DudukMotion.NavigationStiffness` | `Float` |
| `DudukMotion.SheetDampingRatio` | `Float` |
| `DudukMotion.SheetStiffness` | `Float` |
| `DudukMotion.ShimmerDurationMs` | `Int` |
| `DudukMotion.ShimmerMaxAlpha` | `Float` |
| `DudukMotion.FrameBudget120HzMs` | `Float` |

## Kontrast hesabı

WCAG sRGB bağıl parlaklık formülüyle `(L_açık + 0.05) / (L_koyu + 0.05)` hesaplandı. BgPrimary, SurfaceLevel1–3 ve SelectedRowBg üzerinde test edilen opak metinler içinde en düşük oranlar:

| Renk | En düşük oran | Zemin |
|---|---:|---|
| TextPrimary | 9.48:1 | SurfaceLevel3 |
| TextSecondary / TextFadedLevel1 / TextFadedLevel2 | 5.81:1 | SurfaceLevel3 |
| TextFadedLevel3 | 6.05:1 | SurfaceLevel3 |
| MetaSlate | 5.48:1 | SurfaceLevel3 |
| LinkCyan / HomeSideBlue | 5.10:1 | SurfaceLevel3 |
| WinText / WinBarGreen | 5.71:1 | SurfaceLevel3 |
| LossText / LossRed | 4.75:1 | SurfaceLevel3 |
| AlertCoral | 5.70:1 | SurfaceLevel3 |
| RankGold | 7.20:1 | SurfaceLevel3 |
| RankSilver | 6.98:1 | SurfaceLevel3 |
| RankBronze | 5.66:1 | SurfaceLevel3 |
| AwaySideGold | 6.87:1 | SurfaceLevel3 |

| Etiket / dolgu | Oran |
|---|---:|
| Beyaz / AccentBlue veya BrandBlue | 5.08:1 |
| Beyaz / WinGreen | 4.75:1 |
| Beyaz / LossBarRed | 5.65:1 |
| Beyaz / LiveBadgeBg | 6.19:1 |
| MajorBadgeText / MajorBadgeBg | 7.34:1 |
| LinkCyan / LinkCyanBg | 5.50:1 |
| BgPrimary / LossRed (Material onError) | 7.83:1 |

Bu oranlar belirtilen çiftler içindir. `WinGreen`, `AccentBlue`, `BrandBlue`, `LossBarRed` ve `LiveBadgeBg` beyaz etiketli dolgulardır; koyu yüzey üzerinde küçük metin olarak kullanılmamalı. Yeni bileşenlerde kazanma metni `WinText`, bağlantı `LinkCyan` kullanır. Ekranların 28 bin satırlık kaynakları bu pakette yoktur; mevcut ekranların bu dolgu renklerini metin olarak kullanması veya ilave alfa uygulaması durumunda AA garanti edilemez. Referans sekme bileşenlerinde sabit 0.55 alfa vardır; tema bunu değiştiremez. 1dp ayırıcılar dekoratif ayrımdır; klavye odağı için ayrıca `FocusRing` gerekir.

## Davranış ve performans sınırları

- Basma ve sekme yayları mevcut yardımcılar üzerinden yeni parametreleri kullanır. Push/pop yardımcıları halen `tween` kullanır; yeni Navigation/Sheet yay tokenları gelecek entegrasyona hazırdır. Tema navigasyonu yeniden bağlamaz.
- `Animasyonlar.kt` sistem animator ölçeğini okuyup kapalıyken snap/None kullanma desteğine zaten sahiptir. Tema tek başına bu yardımcıların ekranlara takılı olduğunu garanti etmez.
- Generic cam ve sheet blur yarıçapı 0dp, üst çubuk 16dp'dir. Generic/sheet yüzeyleri opaktır. 0dp Haze modifier çağrısını kaldırmaz. Referans çubuk bileşenlerinin sabit 10dp gölgesi değişmeden kalır; liste kartları için blur/gölge yasak tasarım kuralı belgede ayrıca belirtilir.
- 120Hz / 8.33ms kare bütçesi hedeftir; cihazda jank, aşırı çizim ve bellek profili ölçülmedi. Metin ölçeği için minimum yükseklik önerilir; mevcut bileşenlerin sabit `.height(...)` kullanımlarını tema kendiliğinden esnetmez.
- Fontun `tnum` desteği cihaz fontuna bağlıdır; sistem sans-serif kullanılır, garanti edilmeyen font asset'i eklenmez.

## Derleme durumu

Bu klasörde Gradle wrapper, Gradle proje dosyası veya Compose bağımlılıkları bulunmuyor. Ağ erişimi kullanıcı tarafından yasak; sunucuda build yapılmadı. Derleme başarılı iddiası yoktur. Kotlin kodu mevcut Compose API biçimini korur; asıl uygulama projesinde `compileDebugKotlin` ve cihaz/erişilebilirlik doğrulaması gereklidir.
