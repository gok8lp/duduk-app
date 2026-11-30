# Düdük bildirimleri — v0.2.1

## Telefonunda test etme

1. v0.2.1 veya üstünü kur.
2. Düdük → Ayarlar → **Sunucudan test bildirimi al** düğmesine bas.
3. Android bildirim izni sorarsa izin ver. Bildirim perdesinde **Düdük · Sunucudan test bildirimi** kartı görünmeli.
4. Görünmüyorsa aynı karttaki **Android bildirim ayarlarını aç** düğmesiyle uygulamayı ve Atamalar kanalını kontrol et.

Bu test, `/v1/notification-test` yanıtını yapılandırılmış sunucu zincirinden alır ve bu telefonda gerçek NotificationManager akışıyla gösterir. Bildirime dokununca Maçlarım açılır. Test gerçek maç/hafta kaydı oluşturmaz. Telefonuna uzaktan erişim veya Firebase/push bağlantısı sağlamaz.

## Otomatik atama bildirimleri

Yeni hafta, kullanıcının yeni/değişen/kaldırılan ataması ve skor değişiklikleri 30 dakikalık senkronizasyonda tespit edilir. Bildirimlerin açık ve Android izninin verilmiş olması gerekir. Sunucu ve telefon ayrı kontrol yaptığı, Android işi erteleyebildiği için kaynakta yayımlandığı anda gelmesi garanti değildir. İlk kurulumdaki mevcut atamalar bildirim yağmuruna dönüşmez; aynı değişiklik ikinci senkronizasyonda tekrar bildirilmez.

## v0.2.1 düzeltmesi

v0.2.0'da sunucu tam arşivi, değişiklik tespitinden önce içe alınıyordu. Arşivde zaten bulunan yeni maç/hafta yerelde biliniyor sayılabildiğinden bildirim atlanabiliyordu. Güncel atamalar artık önce önceki yerel durumla karşılaştırılır; tam arşiv daha sonra birleştirilir. Bildirim izni/kanalı kapalıyken hatırlatma gönderilmiş olarak işaretlenmez.

## Doğrulama

- Regresyon testi düzeltmeden önce yeni hafta/atama senaryosunda başarısız oldu; düzeltmeden sonra geçti.
- 53 JVM testi: yeni hafta, yeni atama, tekrarları önleme, ilk kurulum, saat değişikliği ve atama kaldırılması dahil.
- 3 sunucu testi: test mesajı ucu yapılandırılmış yetkilendirmeyi uygular ve arşive yazmaz.
- Android 15 sunucu emülatöründe gerçek bildirim kartları, izin kapalı/açık durumları ve sunucudan alınan test mesajı ayrıca kontrol edildi. Kişisel telefondaki sonuç, kullanıcının yukarıdaki düğmeyle denemesiyle doğrulanabilir.
