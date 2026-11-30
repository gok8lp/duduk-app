# Düdük Sunucu Arka Ucu (`duduk-server`)

`assignr`, `ankarabasket.org.tr` (`days` RSC flight) ve `TBF WebAPI` verilerini düzenli aralıklarla çekip kalıcı olarak `data/arsiv.json` içinde biriktiren, hakem istatistiklerini hesaplayan ve Android uygulamasındaki `SunucuKaynagi` ile birebir uyumlu `/v1/...` uçlarını sunan hafif Docker servisi.

## Uçlar

| Uç | Açıklama |
|---|---|
| `GET /v1/health` | Servis durumu, son güncelleme zamanı ve arşivdeki toplam maç sayısı |
| `GET /v1/assignr/recent-weeks` | Hakem atamaları önbelleği |
| `GET /v1/assignr/recent-weeks/masa` | Masa görevlileri atamaları önbelleği |
| `GET /v1/assignr/venues` | Salon koordinatları |
| `GET /v1/ankarabasket/days` | Ana sayfa `days` JSON dizisi |
| `GET /v1/tbf/standings?activityId=22328` | TBF puan durumu zarfı |
| `GET /v1/tbf/matches?activityId=22328&week=*` | TBF maç listesi zarfı |
| `GET /v1/tbf/catalog?season=2026-2027` | TBF lig kataloğu zarfı |
| `GET /v1/archive` | Birleştirilmiş tam yerel arşiv (`arsiv.json`) |
| `GET /v1/stats?referee=AHMET+GÖKALP+GÖKSU` | Hesaplanmış hakem istatistiği |

## Kurulum (Tailscale Serve & Cloudflare Tunnel)

1. Konteyneri yalnız `127.0.0.1:18420` üzerinde çalıştırın:
   ```sh
   docker compose up -d --build
   ```
2. Tailscale Serve üzerinde boş bir tailnet-içi portta (`18443`) yayınlayın:
   ```sh
   tailscale serve --bg --https=18443 http://127.0.0.1:18420
   ```
   Böylece tailnet içinden `https://sunucu.ornek-tailnet.ts.net:18443` adresinden erişilir.
3. Cloudflare Tunnel (`/etc/cloudflared/config.yml`) için eklenecek `ingress` kuralı (onay sonrası):
   ```yaml
   - hostname: duduk.example.com
     service: http://127.0.0.1:18420
   ```

## Yenileme ve sağlık durumu

Kaynak taraması varsayılan olarak **30 dakikada bir** yapılır (`DUDUK_POLL_SECONDS=1800`). TBF puan ve maç önbelleği 30 dakika, daha seyrek değişen lig kataloğu 24 saat tutulur. `/v1/health`, tarama aralığını, son taramayı, her kaynağın son başarılı çekim zamanını ve son kaynak hatalarını döndürür. Başarısız çekimde eski arşiv korunur; kaynağın başarı zamanı ileri alınmaz.

Mevcut dağıtımın başka ayarlarını değiştirmeden aralığı güncellemek için:

```sh
docker compose -f docker-compose.yml -f docker-compose.refresh.yml up -d --build --no-deps duduk-server
```

Android istemci de 30 dakikalık WorkManager işi kurar; açık uygulama 30 dakikada bir kontrol eder. Telefonun pil/bağlantı kısıtları arka plan işini geciktirebilir. Sunucu ve telefonun ayrı tarama döngüleri nedeniyle kaynak değişikliğinin görünmesi bir döngüden uzun sürebilir. Firebase/push kullanılmaz.

Sunucu testleri (canlı kaynaklara istek atmaz): `python -m unittest discover -s server -p 'test_*.py'`.

## Telefon bildirim testi

`GET /v1/notification-test`, diğer veri uçlarıyla aynı yetkilendirme ve hız sınırına tabi bir test mesajı döndürür. v0.2.1 uygulamasındaki Ayarlar → Sunucudan test bildirimi al düğmesi bunu telefonda gösterir. Arşivi/atamaları değiştirmez ve push yayını yapmaz. Ayrıntılar: `docs/BILDIRIMLER.md`.
