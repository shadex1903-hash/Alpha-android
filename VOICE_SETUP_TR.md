# ALPHA canlı ses altyapısı kurulumu

Bu dal, Android uygulamasına LiveKit ses istemcisini ve Firebase üzerinden güvenli erişim bileti üretimini ekler. LiveKit API secret hiçbir zaman Android APK içine konulmaz.

## Gerekenler

1. Firebase projesi: `alpha-86532`.
2. LiveKit Cloud projesi: https://cloud.livekit.io/
3. LiveKit sunucu adresi (`wss://...`), API Key ve API Secret.
4. Firebase projesinde Cloud Functions dağıtımı için Blaze (kullandıkça öde) planı ve etkin faturalandırma.
5. Firebase CLI erişimi olan bir terminal (Google Cloud Shell kullanılabilir).

## Firebase Function secret değerleri

LiveKit Cloud'da proje oluşturup sunucu adresi, API Key ve API Secret bilgilerini al. Bunları sohbete veya GitHub'a düz metin olarak gönderme.

Terminalde:

```bash
firebase login
firebase use alpha-86532
firebase functions:secrets:set LIVEKIT_API_KEY --project alpha-86532
firebase functions:secrets:set LIVEKIT_API_SECRET --project alpha-86532
firebase functions:secrets:set LIVEKIT_URL --project alpha-86532
```

Her komut istediğinde LiveKit panelindeki karşılık gelen değeri gir.

## Fonksiyonu dağıt

Proje kök dizininde:

```bash
cd functions
npm install
cd ..
firebase deploy --only functions:createVoiceToken --project alpha-86532
```

Fonksiyon sadece oturum açmış kullanıcılara ve Firestore'da aktif odanın üyesi olanlara 15 dakikalık ses erişim bileti verir.

## Android derlemesi

GitHub Actions içindeki **ALPHA voice foundation checks** iş akışı Android debug derlemesini ve Firebase Function JavaScript sözdizimi kontrolünü çalıştırır.

## Bu aşamanın sınırları

- Gerçek LiveKit ses aktarımı için yukarıdaki LiveKit hesabı ve Firebase Function dağıtımı zorunludur.
- Bu ilk entegrasyonda odaya katılan üyeler ses yayınlayabilir. Konuşmacı koltuğu, dinleyici sırası, moderatör susturması ve oda sahibinin konuşmacı yetkisi sonraki aşamada rol tabanlı olarak uygulanmalıdır.
- Bu dal tek başına BlindID'nin tüm özelliklerini tamamlamaz. Arkadaşlık, birebir arama, sohbet, hediye/cüzdan, Plus ödemeleri, oyunlar ve güvenlik/moderasyon sistemleri ayrı geliştirme aşamalarıdır.
