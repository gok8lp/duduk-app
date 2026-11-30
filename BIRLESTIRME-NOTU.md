# Birleştirme notu

HLTV arayüz dönüşümü esas alınarak `ad-eslestirme-v0.2.2` işlevleri birleştirildi.

## app/src/main/kotlin/com/flugel/duduk/MainActivity.kt
HLTV koyu sistem çubukları ve açılış akışı korundu.
Bildirim ve widget intent’lerinin tekrar işlenmesi tek `acilisOlayi` sayacına bağlandı; mükerrer sayaç kaldırıldı.

## app/src/main/kotlin/com/flugel/duduk/data/store/AyarlarDeposu.kt
`duduk_ayarlar` adı ve iki dalın tüm ayar anahtarları korundu; toleranslı ad eşleştirmesi gelişmiş ayarlarla birleştirildi.
Varsayılan yenileme 30 dakika yapıldı; sıklık seçenekleri, arama geçmişi ve sunucu arşivinin tazelik alanı korundu.

## app/src/main/kotlin/com/flugel/duduk/ui/DudukViewModel.kt
HLTV arama, takım/profil analizi, yıldız v2 ve ayar işlevleri korundu; veri hazırlık durumu ile sunucudan bildirim testi eklendi.
Tek yenileme döngüsü gelişmiş sıklık ayarını kullanıyor; varsayılan 30 dakika ve bildirim testinde iptal yayılımı korunuyor.

## app/src/main/kotlin/com/flugel/duduk/ui/nav/DudukNav.kt
HLTV gezinme yapısı, arama ve takım rotaları korundu; eski sekme yapısı yeniden eklenmedi.
İki taraftan gelen aynı `HakemProfil` rotası tek tanıma indirildi.

## app/src/main/kotlin/com/flugel/duduk/ui/components/CamBilesenleri.kt
HEAD tarafının HLTV/Haze cam görünümü ve kart bileşenleri korundu.
Dışarıdan gelen `Modifier` kök bileşene bağlandı; aynı bileşenin ikinci uygulaması bırakılmadı.

## app/src/main/kotlin/com/flugel/duduk/ui/theme/Theme.kt
HLTV koyu renk paleti, tipografi ve şekil sistemi esas alındı.
Ripple davranışı korundu; eski görünüm sistemiyle ikinci bir tema oluşturulmadı.

## app/src/main/kotlin/com/flugel/duduk/ui/screens/AyrintiVeAyarlarScreens.kt
HLTV ayar grupları ve alternatif hakem adları korundu; sunucu üzerinden telefonda bildirim testi cam ayar bölümüne bağlandı.
Android 13 bildirim izni ve sistem ayarlarına yönlendirme, maskelenmiş API anahtarı ve canlı saat işlevleri korundu.

## app/src/main/kotlin/com/flugel/duduk/ui/screens/BenVeKazancScreens.kt
HEAD tarafının profil, istatistik ve kazanç arayüzü korundu.
Ücret düzenleme, tarifeyi sıfırlama ve eksik ücret gösterimi tek uygulama olarak birleştirildi.

## app/src/main/kotlin/com/flugel/duduk/ui/screens/HakemProfilScreen.kt
HLTV grafik, rol, salon ve partner bilgilerini gösteren zengin profil tek ekran olarak korundu.
Gelen hesaplayıcı Tümü/Geçmiş/Gelecek filtrelerine ve sayaçlarına bağlandı; seçim saklanıyor, gelecek maçlar artan tarihle sıralanıyor.

## app/src/main/kotlin/com/flugel/duduk/ui/screens/HomeScreen.kt
HEAD gezinmesi, Haze, animasyonlar, arama, takım analizi ve tek `acilisOlayi` akışı korundu.
Veri hazırlık durumuna bağlı iskelet gösterimi eklendi; Ayarlar ekranındaki sunucu bildirim testi ViewModel işlevine bağlandı.

## app/src/main/kotlin/com/flugel/duduk/ui/screens/MaclarVeFiksturScreens.kt
HLTV fikstür, filtreler ve yıldız gösterimi korundu.
Geçmiş/gelecek ayrımı gerçek maç saatini kullanıyor; canlı saat ve gün değişimi işlevleri birleştirildi.

## app/src/main/kotlin/com/flugel/duduk/ui/screens/PuanVeHakemlerScreens.kt
HEAD puan durumu ve hakem listesi görünümü ile profile tıklama akışı korundu.
Kullanıcı vurgusu toleranslı `ayniKisi` eşleştirmesine bağlandı; grup seçimi `rememberSaveable` ile saklanıyor.

## app/src/main/kotlin/com/flugel/duduk/domain/HakemProfilHesaplayici.kt
Otomatik birleşimin oluşturduğu ikinci `domain.HakemProfili` veri tipi, `HakemGecmisGelecekProfili` olarak adlandırılarak bildirim çakışması giderildi.
Geçmiş/gelecek ayrımı ve yalnız geçmiş maçlardan aylık, lig ve rol hesapları korundu; HLTV’nin zengin profil tipiyle birlikte çalışıyor.

## server/app.py
Sunucu tarama aralığı 1800 saniye ve TBF yenilemesi 30 dakika olarak birleştirildi.
Kaynak tazeliği, health bilgileri ve bildirim testi işlevleri korundu.

## server/docker-compose.yml
`DUDUK_POLL_SECONDS` değeri 1800 olarak korundu.
Sunucunun 30 dakikalık tarama davranışı Compose yapılandırmasına bağlandı.

## app/build.gradle.kts
Sürüm adı `0.3.0` yapıldı; HEAD versionCode 1 ve gelen versionCode 4 karşılaştırılarak sonraki değer 5 seçildi.
HLTV arayüzünün Haze bağımlılıkları korundu.

## Doğrulama ve indeks durumu

Bağımsız statik son kontrol kabul edildi; mükerrer bildirim/sınıf tanımı saptanmadı.
HEAD’in 22 ve gelen dalın 12 DataStore anahtarının tamamının korunduğu doğrulandı.
`grep -rn "^<<<<<<<\|^>>>>>>>" app server` çakışma işareti bulmadı; `git diff --check` temiz sonuçlandı.
Derleme, Gradle, ağ erişimi ve git commit yapılmadı.

`git add` denendi ancak aşağıdaki hata nedeniyle dosyalar stage edilemedi:

```text
fatal: Unable to create '/home/gokalp/Projects/duduk/.git/worktrees/wt-birlesik/index.lock': Read-only file system
```

Git çalışma ağacı indeksinin bulunduğu `.git` yolu izinli çalışma alanının dışında ve salt okunur olduğundan indekste 14 dosya hâlâ U durumundadır; dosya içeriklerinde çakışma işareti yoktur.
Kullanıcı kendi yazılabilir ortamında çözülen dosyalar ve bu not dosyası için `git add` çalıştırmalıdır.
