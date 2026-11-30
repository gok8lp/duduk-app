# Düdük tasarım sistemi

Sürüm: 24 Kasım 2026 · Android / Kotlin / Jetpack Compose / Material 3 · koyu tema.

Düdük bir basketbol hakeminin günü içinde hızla tarayabildiği, güven veren bir çalışma aracıdır. Kalite hedefi; Instagram'ın iOS sürümündeki açık hiyerarşi, kesintisiz kaydırma ve doğrudan geri bildirim hissidir. Android'in sistem yazı tipini, geri hareketini, erişilebilirliğini ve gezinme kurallarını kullanır.

## 1. Görsel dil

- **İçerik önce gelir.** Skor ve saat en belirgin veri; takım adı ikinci, lig/salon/tarih üçüncü katmandır. Bir satırda en fazla bir vurgu alanı kullanılır.
- **Katmanlar tonla ayrılır.** Mürekkep mavisi ana zemin üzerinde kart, iç yüzey ve seçili yüzey kademeleri vardır. Saf siyah zemin, her karta cam efekti, yoğun dış çizgi ve büyük gölge kullanılmaz.
- **Boşluk düzen kurar.** Dış kenar 16dp; gruplar arasında 24–32dp; aynı gruptaki veriler arasında 4–12dp. Görsel yoğunluk, küçük yazıyla değil gereksiz süsleri kaldırarak azaltılır.
- **Renk bir anlam taşır.** Mavi eylem/seçim; yeşil kazanma; kırmızı kayıp/hata/canlı; altın öne çıkarma ve deplasman ayrımıdır. Rengin yanında metin, ikon veya durum etiketi bulunur.
- **Sadelik tutarlıdır.** Aynı eylem her ekranda aynı ikon, dokunma alanı, tipografi ve basma tepkisini kullanır. Kaydırılabilir içerik büyük başlığın altında hemen başlar.

## 2. Renkler

Koyu değerler `kotlin/Color.kt` içindeki `DudukHltvColors` ile eşleşir. Eski nesne adı uyumluluk için korunmuştur. Açık sütunu gelecek uygulama için öneridir; `DudukTheme`, `darkTheme=false` veya `dynamicColor=true` verilse de **koyu** kalır. `LightColors` da mevcut davranış gereği koyu şemanın takma adıdır.

### Zemin, metin ve eylem

| Token | Koyu | Açık öneri | Kullanım |
|---|---|---|---|
| `BgPrimary` | `#171C24` | `#F3F5F8` | Ekran zemini |
| `BgHeaderDivider` | `#131820` | `#E5E9EF` | En alt katman / üst çubuk sınırı |
| `SurfaceLevel1` | `#202733` | `#FFFFFF` | Kart, sheet, ana içerik yüzeyi |
| `SurfaceLevel2` | `#2A3442` | `#EAF0F6` | İç yüzey / seçili kart |
| `SurfaceLevel3` | `#354151` | `#DDE5EE` | Rozet / küçük iç yüzey |
| `RowOdd` / `RowEven` | `#202733` / `#242D39` | `#FFFFFF` / `#F5F7FA` | Hafif zebra; ayırıcıya alternatif |
| `SurfaceMuted` | `#435163` | `#DDE5EE` | Pasif grafik; metin yerine kullanılmaz |
| `SelectedRowBg` | `#223C59` | `#E1EEFF` | Seçili satır; ayrıca seçim ikonu/çizgisi |
| `TextPrimary` | `#F3F5F7` | `#18212D` | Takım, skor, başlık |
| `TextSecondary` | `#B8C3D1` | `#4C5B6D` | Tarih, salon, yardımcı metin |
| `TextPureWhite` / `TextNearWhite` | `#FFFFFF` / `#F8FAFC` | `#FFFFFF` / `#18212D` | Koyu dolgu üstü / güçlü vurgu |
| `TextFadedLevel1` / `TextFadedLevel2` / `TextFadedLevel3` | `#B8C3D1` / `#B8C3D1` / `#BCC7D5` | `#4C5B6D` | Eski ekranlarda yardımcı metin; saydamlıkla soldurma yapılmaz |
| `MetaSlate` | `#B0BECE` | `#526174` | Kaynak ve tarih |
| `BrandBlue` | `#1769E0` | `#0862D2` | Beyaz yazılı dolu düğme |
| `AccentBlue` | `#1769E0` | `#0862D2` | Beyaz etiketli eylem dolgusu; bağlantı/ikon için `LinkCyan` |
| `LinkCyan` / `LinkCyanBg` | `#70BCFF` / `#213D59` | `#0066B8` / `#E1F0FF` | Bağlantı / seçili hap |
| `BorderLevel1` / `BorderLevel2` / `BorderLevel3` | `#34404F` / `#435163` / `#536377` | `#D5DEE9` / `#C5D1DF` / `#B5C3D4` | Gerektiğinde yüzey sınırı |
| `BorderSubtle` / `ListDivider` | `#24FFFFFF` / `#1AFFFFFF` | `#1F18212D` / `#1418212D` | Dekoratif, metin kontrastı gerektirmez |

Tam ARGB değerlerinin tek kaynağı `Color.kt` dosyasıdır; tabloda saydam renkler `#AARRGGBB`, opak renkler `#RRGGBB` biçiminde gösterilir. Önizleme, sistemin örnek kullanımını gösterir.

### Anlamsal renkler

| Token | Koyu | Anlam / eşlik eden bilgi | Açık öneri |
|---|---|---|---|
| `WinGreen` / `WinBarGreen` | `#23834C` / `#62D694` | Beyaz etiketli kazanma rozeti / galibiyet çubuğu; “G” etiketi | `#127541` / `#18864C` |
| `LossRed` / `LossBarRed` | `#FF8F96` / `#B83948` | Kayıp/hata metni / mağlubiyet çubuğu; “M” etiketi | `#BE3041` / `#A52A3B` |
| `AlertCoral` | `#FFAAA5` | Uyarı; açıklama metni ve ikon | `#BD3948` |
| `LiveBadgeBg` | `#B42D40` | “CANLI” yazılı koyu kırmızı rozet; beyaz metin | `#B52940` |
| `MajorBadgeBg` / `MajorBadgeText` | `#513920` / `#FFCD8A` | Özel maç zemini / metni | `#FFF0DC` / `#855014` |
| `StarGold` / `FeaturedGold` | `#FFD16A` / `#FFCB55` | Favori / öne çıkan; yıldız ikonu | `#866200` / `#866200` |
| `RankGold` / `RankSilver` / `RankBronze` | `#FFD16A` / `#CCD5DF` / `#E9B58F` | İlk üç sıra; sıra numarası her zaman görünür | `#866200` / `#586573` / `#9A5935` |
| `HomeSideBlue` / `AwaySideGold` | `#70BCFF` / `#FFCB55` | Ev / deplasman; takım adı ve konumu esas | `#0862D2` / `#866200` |
| `ShadowScrim` | `#66000000` | Modal arka planı; içerikle etkileşimi keser | `#66000000` |
| `PressScrim` | `#14000000` | Basma kararması; ölçek ve ripple ile birlikte hafif | `#0F000000` |

Yeni ön plan tokenları `WinText=#62D694`, `LossText=#FF8F96`, `FocusRing=#70BCFF`; iskelet tokenları `SkeletonBase=#2A3442` ve `SkeletonHighlight=#354151` değerindedir. Açık önerileri sırasıyla `#127541`, `#BE3041`, `#0862D2`, `#EAF0F6`, `#DDE5EE` olur.

Cam renkleri (`GlassSurface*`, `GlassTopBar*`, `GlassSheet*`) ilgili opak yüzeyden türetilir. Saydam üst çubuk arkasında hareketli içerik olduğunda son bileşik rengin kontrastını kontrol et; okunabilirlik bozulursa opak yüzeye geç. `GlassBorderLight/Strong`, `GlassHighlightTop/Mid`, `GlassPillIndicator/Border` yalnız camın sınırı ve seçimi içindir.

### Cam ve etkileşim tokenları

| Token | Koyu (ARGB) | Açık öneri (ARGB) |
|---|---|---|
| `GlassSurfaceAndroid12` / `GlassSurfaceLegacy` | `#FF202733` / `#FF202733` | `#FFFFFFFF` / `#FFFFFFFF` |
| `GlassSurfaceSelectedAndroid12` / `GlassSurfaceSelectedLegacy` | `#FF2A3442` / `#FF2A3442` | `#FFEAF0F6` / `#FFEAF0F6` |
| `GlassTopBarAndroid12` / `GlassTopBarLegacy` | `#F2171C24` / `#FF171C24` | `#F2F3F5F8` / `#FFF3F5F8` |
| `GlassSheetAndroid12` / `GlassSheetLegacy` | `#FF202733` / `#FF202733` | `#FFFFFFFF` / `#FFFFFFFF` |
| `GlassBorderLight` / `GlassBorderStrong` | `#14FFFFFF` / `#24FFFFFF` | `#1418212D` / `#2418212D` |
| `GlassHighlightTop` / `GlassHighlightMid` | `#0AFFFFFF` / `#00FFFFFF` | `#00FFFFFF` / `#00FFFFFF` |
| `GlassPillIndicator` / `GlassPillIndicatorBorder` | `#FF223C59` / `#6670BCFF` | `#FFE1EEFF` / `#660862D2` |

**Kontrast sözleşmesi:** normal metin en az 4.5:1; büyük metin en az 3:1; anlam taşıyan ikon/odak konturu en az 3:1. Metinler AA hedefine göre opaktır. Mavi tokenların hepsi birbiri yerine kullanılmaz: parlak `LinkCyan` üzerinde beyaz küçük metin kullanma; beyaz yazılı düğme `BrandBlue` veya `AccentBlue` çiftini kullanır. Eski `WinGreen` beyaz rozet dolgusu olarak korunur, koyu yüzey üstü metinde yeni `WinText` kullanılır. `LossRed` ise açık ön plandır; beyaz etiketli kırmızı dolgu için `LossBarRed` kullanılır. Aynı eski tokenı hem metin hem beyaz etiketli dolgu olarak kullanan değiştirilmemiş ekranların tüm çiftlerinde AA garanti edilemez. Durum metni kendi yüzeyinde ölçülür. İnce dekoratif ayırıcı için 3:1 şartı aranmaz; tıklanabilir bir alanın tek sınırıysa kontrast yükseltilir.

Kontrol edilen örnekler: beyaz/`BrandBlue` **5.08:1**, beyaz/`WinGreen` **4.75:1**, beyaz/`LiveBadgeBg` **6.19:1**. `SurfaceLevel3` üstünde `TextSecondary` **5.81:1**, `LinkCyan` **5.10:1**, `LossText` **4.75:1**. Aynı yüzeyde eski `WinGreen` metni **2.18:1**, `AccentBlue` metni **2.04:1** olduğundan yeni ön plan tokenları gerekir.

## 3. Tipografi

Sistem sans-serif (`DudukFont`) kullanılır; SF Pro veya başka bir font dosyası eklenmez. `sp` sistem font ölçeğine uyar. Aşağıdaki ölçek `DudukType` nesnesindedir; `DudukHltvType` ve Material 3 eşlemeleri mevcut ekranların adlarını korur.

| Rol | Boyut / satır yüksekliği (sp) | Ağırlık | Harf aralığı (sp) | Kullanım |
|---|---:|---|---:|---|
| `LargeTitle` | 34 / 41 | Bold 700 | −0.4 | Ekran açılış başlığı |
| `Title1` | 28 / 34 | Bold 700 | −0.3 | Önemli bölüm |
| `Title2` | 22 / 28 | SemiBold 600 | −0.2 | Ekran başlığı / sheet |
| `Title3` | 20 / 25 | SemiBold 600 | −0.1 | Kart grubu |
| `Headline` | 17 / 22 | SemiBold 600 | −0.1 | Takım adı / üst çubuk |
| `Body` | 17 / 24 | Normal 400 | 0 | Okuma metni |
| `Callout` | 16 / 22 | Normal 400 | 0 | Satır içi açıklama |
| `Subhead` | 15 / 20 | Normal 400 | 0 | İkincil bilgi |
| `Footnote` | 13 / 18 | Normal 400 | 0.1 | Tarih / salon |
| `Caption` | 12 / 16 | Normal 400 | 0.2 | Sütun başlığı |
| `Caption2` | 11 / 14 | Medium 500 | 0.2 | Kısa rozet |

Skor, maç saati, sıra, puan ve değişen sayaçlarda `DudukNumericFont` + `fontFeatureSettings = "tnum"` kullan. Tabular rakamlar her sayıya eşit genişlik verir; font desteği cihaz fontuna bağlıdır. Skor alanının genişliği ayrıca ayrılır: `9–9 → 100–100` değişimi satırı kaydırmaz. Sayısal stillerde mevcut `DisplayStat44/28`, `TitleStat20`, `Numeric16/13` adları korunur. Uzun takım adlarında 2 satıra izin ver; kritik saat/sonuç kırpılmaz. Tümü büyük harf yalnız kısa bölüm etiketi veya rozet içindir; geniş harf aralığı uzun Türkçe metne uygulanmaz.

**Dynamic Type yaklaşımı:** sabit `height` yerine `heightIn(min=…)`, minimum dokunma alanı ve içerik sarmalama kullan. 1.0, 1.3, 1.5 ve 2.0 font ölçeklerinde kontrol et. Büyük metinde ikincil sütun alt satıra taşınır; puan tablosu gerekirse yatay kayar. Bu dosya güncellemesi mevcut ekranların sabit yüksekliklerini otomatik `heightIn` yapmaz; bu davranış sonraki ekran uygulamalarının kabul ölçütüdür.

## 4. Boşluk, köşe ve yükseklik

| Ölçek | Token | Değer | Kullanım |
|---|---|---:|---|
| Temel | `DudukSpacing.xs` | 4dp | İkon–kısa etiket arası |
| Küçük | `sm`, `md` | 8dp | Yakın veri / aynı grup |
| Standart | `base`, `lg` | 12dp | Kart içi dikey / satır boşluğu |
| Kenar | `xl` | 16dp | Ekran ve kart yatay kenarı |
| Geniş | `xxl` | 20dp | Kompakt bölüm geçişi |
| Bölüm | `xxxl` | 24dp | Bölüm aralığı |
| Optik istisna | `xxs` | 2dp | Çok küçük ikon/rozet optik düzeltmesi; yerleşim ızgarası değildir |

4pt ızgara esas alınır; 1 fiziksel piksel çizgi ve 2dp optik düzeltme açık istisnalardır. Köşelerde `DudukShape`: Micro 4, ExtraSmall 8, Small 12, Medium 16, Chip/Large 20, ExtraLarge 28dp; Pill %50. `DudukRadius` aynı köşe tokenlarının Dp karşılıklarını sağlar. Compose `RoundedCornerShape` gerçek iOS continuous/squircle eğrisi değildir; düşük kontur kontrastı ve iç içe yarıçaplarla benzer sakin his elde edilir. Yeni bağımlılık veya özel path eklenmez.

Ana yüzeyler 0dp gölge kullanır. Kartın katmanını ton farkı ve gerekirse `cardBorderWidth` ile anlat. Modal, scrim ile ayrılır; büyük yayılan gölge yoktur. Liste ayırıcıları logodan sonraki metin ekseninde başlar. `dividerThickness`/`cardBorderWidth` 1dp uyumlu tokenlardır; gerçek hairline gereken çizimde piksel yoğunluğuna göre 1 fiziksel px seçilir. 1dp ile 1px aynı değildir.

## 5. Bileşen sözleşmeleri

Ölçüler varsayılan yazı ölçeğinde **minimum**dur. Sistem çubukları için `WindowInsets` ayrıca eklenir; çubuğun yüksekliğine status/navigation inset gömülmez. Aşağıdaki bileşenler tasarım tarifidir; referans bileşen dosyaları bu görevde değiştirilmez.

### Maç satırı

| Özellik | Token / değer |
|---|---|
| Yükseklik / iç boşluk | `listRowMatchHeight` 72dp min; yatay `xl` 16, dikey `lg` 12dp |
| Yüzey / seçim | `SurfaceLevel1`; seçimde `SelectedRowBg` + mavi gösterge |
| Köşe / logo | `DudukShape.Small` 12dp; `teamLogoRow` 40dp |
| Metin | Takım `Headline`; metadata `Footnote`/`TextSecondary` |
| Skor / saat | `TitleStat20`, `TextPrimary`, `tnum`; sabit ayrılmış alan |
| Canlı / ayırıcı | `LiveBadgeBg` + beyaz “CANLI”; grup içinde `ListDivider`, dışta gölge yok |

İki takım + saat tek bakışta okunur. Tüm satır bir eylemse tek dokunma hedefidir; içteki favori gibi ayrı eylem 48dp alan alır. 72dp basit satır içindir; salon/hakem listesi eklenen ayrıntılı kart doğal yüksekliğe büyür.

### Puan tablosu satırı

| Özellik | Token / değer |
|---|---|
| Satır / sıra sütunu | `listRowCompactHeight` 52dp min; `rankColumnWidth` 40dp |
| Yüzey | `RowOdd` / `RowEven`; zebra çok hafif, ayrıca her satıra kutu yok |
| Metin / sayı | Takım `Callout`/`TextPrimary`; istatistik `Numeric13`, `tnum` |
| Kazanma / kaybetme | `WinText` “G”, `LossText` “M”; yalnız renk kullanılmaz |
| Kenar / ayırıcı | Yatay 16dp; `ListDivider` 1dp, sağa hizalı eşit sayısal sütun |

### Filtre hapı

| Özellik | Token / değer |
|---|---|
| Görsel yükseklik / hedef | `chipHeight` 48dp; dış hedef en az 48dp |
| Köşe / yatay boşluk | `DudukShape.Chip` 20dp; `lg` 12dp |
| Pasif | `SurfaceLevel2`, `TextSecondary`, kontur yok |
| Seçili | `LinkCyanBg`, `LinkCyan`, ek onay işareti veya belirgin ağırlık |
| Metin / satır | `Subhead` SemiBold; `filterRowHeight` 56dp |

### Alt sekme çubuğu

| Özellik | Token / değer |
|---|---|
| Yükseklik / dış kenar | `bottomBarHeight` 64dp + sistem inset; `bottomBarOuterMargin` 12dp |
| İkon / hedef | `navIconSize` 24dp; en az 48×48dp |
| Etiket | `BottomNavLabel`; seçili `LinkCyan`, diğer `TextSecondary` |
| Yüzey / seçim | Opak `SurfaceLevel1`; `GlassPillIndicator` ile sakin seçili zemin |
| Köşe / blur | `Pill`; yalnız bu çubukta isteğe bağlı tek blur katmanı; opak varsayılan |
| İçerik alt payı | `bottomListPadding` + navigation inset; son satır çubuğun altında kalmaz |

En fazla 5 üst düzey hedef. Etiketler her zaman görünür. Yeni bir sekme seçimi veriyi baştan yüklemez; kaydırma konumu korunur. Bunlar gezinme katmanında uygulanacak davranışlardır.

### Üst çubuk

| Özellik | Token / değer |
|---|---|
| Yükseklik / hedef | `topBarHeight` 56dp + status inset; `topBarTouchTarget` 48dp |
| Başlık | `TopBarTitle`, `TextPrimary`; aksiyonlar 24dp ikon |
| Yüzey | Durgunken `BgPrimary`; içerik altından geçerken `GlassTopBar*` veya opak yüzey |
| Ayrım / blur | `ListDivider`/`GlassBorderLight`; `glassTopBarBlurRadius` 16dp, tek katman |
| Başlık davranışı | Uzun başlık kısalır; ekran başlığı gövdede tam görünür; gözle görünür sıçrama yok |

### Kart

| Özellik | Token / değer |
|---|---|
| Yüzey / köşe | `SurfaceLevel1`; standart `Small` 12dp, öne çıkan `Medium` 16dp |
| İç boşluk / aralık | 16dp; kartlar arası 12dp |
| Sınır / yükseklik | Gerekirse `BorderLevel1`, 1dp; gölge 0dp; içerik kadar yükseklik |
| Vurgu | Tek mavi eylem veya durum rozeti; cam/blur kullanılmaz |
| Görsel | `featuredAspectRatio` 16:9 alanı yüklenmeden önce ayrılır |

### Boş durum

| Özellik | Token / değer |
|---|---|
| Yerleşim | İlgili bölümün içinde; yatay 24, dikey 32dp; sabit ikon alanı 48dp |
| İkon / başlık | 32dp outline ikon `TextSecondary`; `Headline`, `TextPrimary` |
| Açıklama | `Footnote` veya `Callout`, `TextSecondary`; en fazla 2–3 kısa satır |
| Eylem | Tek gerekçeli eylem; `buttonHeight` 48dp; `BrandBlue` + beyaz |
| Yüzey / boşluk | `SurfaceLevel1`, `Medium` 16dp; ikon–başlık 16, metin–eylem 20dp |

“Henüz görev yok” gerçek boş durumdur; “Görevler yüklenemedi” hata durumudur ve yeniden deneme sunar. Filtre sonucu boşsa “Filtreleri temizle” gösterilir; ağ hatası filtreden kaynaklanıyormuş gibi anlatılmaz.

## 6. İkonlar

Material Symbols **Rounded, outlined** tek aile olarak kullanılır; varsayılan 24dp, 400 ağırlık, 0 fill, 0 grade, 24 optical size. Bu görev yeni ikon bağımlılığı/fontu eklemez; mevcut Compose vektörleri aynı optik ağırlıkta seçilir. Statik önizlemedeki inline SVG'ler 24 birim viewBox ve 1.8 birim yuvarlak uçlu çizgiler kullanır.

Dolgu yalnız aktif sekme/favori gibi açık durum değişiminde kullanılabilir; aynı çubukta farklı kalınlıkta aileler karıştırılmaz. Küçük 16dp ikon dekoratiftir; dokunma alanı yine 48dp'dir. Anlam taşıyan ikona erişilebilir açıklama ver; görünür metinle tekrarlanan dekoratif ikona `contentDescription=null` kullan. İkon tek başına “canlı”, “hata” veya galibiyet anlamını taşımaz.

## 7. Mikro etkileşim ve geçiş

Basma başlangıcında 1 → **0.97**, bırakmada → 1.0. `graphicsLayer` içinde `scaleX/scaleY` okunur; yerleşim ölçüsü değişmez. Hafif `PressScrim` kullanılabilir. Kart içeriği ve arka plan birlikte küçülür; yanındaki satırlar oynamaz. Etkileşim iptalinde ölçek geri döner; kaydırma hareketi yanlışlıkla seçim sayılmaz.

| Hareket | dampingRatio / stiffness | Tarif |
|---|---|---|
| Basma | `DudukMotion.PressDampingRatio=0.86` / `PressStiffness=700` | Hızlı, kontrollü; sürekli titreşim yok |
| Sekme göstergesi | `TabDampingRatio=0.90` / `TabStiffness=500` | Konuma kısa yay; metin boyutu değişmez |
| Favori | `FeedbackDampingRatio=0.72` / `FeedbackStiffness=600` | Tek küçük overshoot; 1.26 gibi büyük patlama yok |
| Satır yer değiştirme | `NavigationDampingRatio=1.0` / `NavigationStiffness=380` | Hafif yay; sabit key ile veri kimliği korunur |
| Push / pop | `NavigationDampingRatio=1.0` / `NavigationStiffness=380` | Ayrıntı sağdan girer, önceki ekran hafif sola paralaks yapar; pop tam tersidir |
| Alt sayfa | `SheetDampingRatio=0.92` / `SheetStiffness=420` | Alttan içerik yüksekliği kadar giriş; scrim hafif fade |

Spring'de süre kesin ms değildir: sönüm, sertlik ve kat edilen mesafeye bağlıdır. Renk/alfa gibi tween geçişleri 160ms (`SURE_HIZLI_MS`), genel durum 240ms (`SURE_ORTA_MS`), favori 280ms, ekran geçişi 320ms olur. Favori ölçeği açılışta 1.12, kapanışta 0.94; canlı nabzı 1400ms içinde 0.90–1.0 alfa ve sabit 1.0 ölçek kullanır. Push/pop tasarımında yön RTL'de uyarlanır; Android predictive back hareketinin ilerlemesi korunur. Sistem geri hareketi özel animasyonla bloke edilmez. Alt sayfa sürükleme sırasında parmağa birebir bağlanır, bırakılınca spring ile kapanır/oturur. Navigation/sheet spring tokenları **tariftir**; yalnız tema dosyasını güncellemek mevcut tween tabanlı geçişleri spring'e dönüştürmez.

**Haptik:** yalnız anlamlı olayda, sistem tercihlerine uyarak kısa geri bildirim: favori açma/kapama, filtre seçiminin değişmesi, alt sayfanın bir durakta oturması. Basma başlangıcı ve bırakmada iki kez titreştirme. Kaydırma, her sekme animasyon karesi veya shimmer için haptik yok. Mevcut Android `LocalHapticFeedback` / platform semantiği kullanılır; iOS API'si veya yeni bağımlılık eklenmez. Bu görev haptik çağrılarını ekranlara eklemez.

Azaltılmış hareket tercihinde tüm kayma/ölçek ve sonsuz animasyonlar durur; seçim anında renk/etiket ile anlaşılır. Referans `Animasyonlar.kt`, sistem animasyon ölçeğini `rememberAnimasyonlarAcikMi` üzerinden okuyabilen yardımcılar içerir; ancak bu yardımcıyı kullanmayan ekranlar tema değişikliğiyle otomatik kapsanmaz.

## 8. Yükleniyor, boş ve hata durumları

İlk yüklemede gerçek satırın yerleşimini koruyan iskelet göster. Basit maç satırı 72dp, puan satırı 52dp, görsel 16:9 alanını baştan ayırır. İçerik geldiğinde 120–160ms alfa geçişi yeterlidir; yükseklik/ölçek animasyonu ve listedeki tüm satırların sırayla uçması yoktur. Font ölçeği arttığında iskelet de gerçek satırın minimumuyla eşleşmelidir; “sabit” alan sabit tipografi varsayımı demek değildir.

İskelet zemini `SkeletonBase`, açık alanı `SkeletonHighlight` olur. Tek, düşük kontrastlı shimmer `ShimmerDurationMs=1200` ile 1.2 saniye periyodunda soldan sağa ilerler; her satırın bağımsız sonsuz transition'ı olmaz. Gradient'i çizim aşamasında hareket ettir; blur, layout değişimi veya parlak beyaz flaş kullanma; `ShimmerMaxAlpha=0.10` üst sınırdır. Ekran görünmezken/azaltılmış harekette shimmer durur. Referans `IskeletGorunumu` şu an alfa nabzı kullanır; bu çalışma onu shimmer'a dönüştürmez.

Yenilemede mevcut veriyi koru ve küçük bir durum göstergesi ekle. Bir hata tüm içeriği boşaltmaz. Resim/logo çözülürken alan önceden ayrılır; hata halinde aynı boyutta baş harf rozeti kalır. “Yükleniyor” erişilebilir metni bir kez duyurulur; her kare değişmez. Boş durum yalnız veri sonucunda gösterilir, yüklemenin bir ara karesi olarak yanıp sönmez.

## 9. Performans ve 120 Hz kabul ölçütleri

120 Hz cihazda bir kare yaklaşık **8.33ms**, 60 Hz cihazda **16.67ms** bütçesindedir. Bu bir tasarım/uygulama hedefidir; tema tokenları tek başına akıcılık garantilemez. Gerçek uygulama, üretime yakın release/profileable derlemede cihaz üzerinde ölçülmelidir.

1. **Blur yalnız sabit üst/alt çubukta.** Listelerde, kartlarda, sheet arkasında ve iç içe yüzeylerde blur yok. Genel `glassBlurRadius` ve sheet blur tokenı 0dp; üst çubuk tek efekt olarak 16dp. Alt çubuk gerekirse üst çubuğun tokenını açıkça kullanır. Android 26–30 opak/yoğun renk fallback kullanır. Saydam katman sayısını sınırlı tut.
2. **Gölge yerine ton ve ayırıcı.** Liste kartlarında shadow 0dp; bir modal için scrim yeterlidir. Mevcut referans alt çubuğunda sabit 10dp shadow bulunduğundan, tema tokenı bunu kaldıramaz; sonraki bileşen düzeltmesinde temizlenmelidir.
3. **Ölçek/alfa/kayma `graphicsLayer` içinde.** Animasyon state'ini composition/layout yerine katman lambdasında oku. Her kare `padding`, `height`, `fontSize` veya liste verisi üretme. Shimmer state'i çizim aşamasında okunur.
4. **Liste kimliği sabit.** Lazy listelerde kalıcı `key`, uygun `contentType`; veri sıralama/formatlama `remember` veya veri katmanında yapılır. Scroll offset'e bağlı her pikselde bütün ekran yeniden compose edilmez; `derivedStateOf` ile eşik durumu izlenir.
5. **Görseller hazır boyutta.** Logo 40–48dp hedefe uygun çözünürlükte decode edilir; disk/ağ/bitmap işleri ana iş parçacığında yapılmaz. Alan ölçüsü yükleme öncesi belirlenir.
6. **Eşzamanlı iş az.** Tüm listedeki öğeler için sonsuz nabız, parlama, blur veya sürekli haptik yok. Canlı işareti yalnız ekranda görünürken hafif alfa nabzı kullanabilir; büyük ölçek nabzı yok.
7. **Ölç ve karşılaştır.** Soğuk açılış, hızlı liste kaydırma, filtre değişimi, ayrıntı push/pop, alt sayfa sürükleme; 60/120Hz, API26 fallback ve düşük bellekli cihaz. Frame timing/jank, aşırı recomposition ve GPU overdraw incelenir. Font ölçeği 2.0, TalkBack ve animasyonlar kapalıyken ayrı kontrol gerekir. Ölçülmemiş 120fps başarısı iddia edilmez.

## 10. Teslim kapsamı ve uygulama sınırı

Bu teslim dört tema dosyasındaki değerleri ve yeni tokenları günceller; mevcut public/internal adlar ve türler korunur. Ekran/bileşen dosyaları değiştirilmez. Bunun sonucu olarak yeni palet, mevcut tipografi eşlemeleri ve kullanılan hareket fonksiyonları yayılır; ancak sabit ekran ölçülerinin yeniden akması, tüm gezinmenin spring olması, haptik entegrasyonu ve her bileşendeki hardcoded gölgenin temizlenmesi sonraki uygulama işi olarak kalır.

`ONIZLEME.html` dış kaynaksız bir statik tasarım maketidir; canlı Android uygulamasının ekran görüntüsü veya performans kanıtı değildir. Önizleme kontrolleri veri değiştirmez ve gezinme yapmaz. Ayrıntılı eski/yeni sembol kontrolü ve doğrulama sınırları `UYUMLULUK.md` dosyasında raporlanır.
