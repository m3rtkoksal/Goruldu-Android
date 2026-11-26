# Görüldü Android

WhatsApp sohbet dışa aktarımından telefonda karne çıkaran uygulama. Mesaj metinleri telefondan çıkmaz. Sunucuya, roast satırı için, yalnızca ad ve sayı özeti gider. Özet de telefonda saklanmaz; saklanan şey hesaplanmış karnedir.

## Çalıştırma

Android Studio’da açıp `app` modülünü çalıştırın. Komut satırından:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

`local.properties` repoya girmez. Örnek anahtarlar `local.properties.example` içindedir.

| Anahtar | Ne işe yarar |
| --- | --- |
| `sdk.dir` | Android SDK yolu |
| `GORULDU_DEBUG_API_BASE_URL` | Debug’da roast sunucusu. Boşsa emülatör için `http://10.0.2.2:5831` |
| `GORULDU_API_BASE_URL` | Yayın derlemesinin roast sunucusu. Boşsa roast şablonuna düşülür, istek atılmaz |
| `GORULDU_APP_KEY` | Sunucu `APP_KEY` istiyorsa `x-app-key` başlığı |

Gizlilik ve kullanım şartları adresi henüz yok. Uygulama `https://example.com/` gösterir. Gerçek sayfalar yazılınca `AppConfig` içinden değiştirilir.

Play aboneliği `goruldu_premium`, planlar `yearly` ve `weekly`. Fiyatı Play verir. Debug derlemede Ayarlar’da premium’u açan bir anahtar vardır.

## Karne

Hesap `app/src/main/java/technology/mika/goruldu/core` altındadır. Kuralların kaynağı [Goruldu-Api](https://github.com/m3rtkoksal/Goruldu-Api) reposundaki `karne/` klasörüdür. `./gradlew :app:testDebugUnitTest` örnek dosyalarla birebir eşleşmeyi de çalıştırır.
