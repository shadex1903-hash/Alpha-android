# ALPHA Android

ALPHA, Kotlin + Jetpack Compose ve Firebase Authentication/Firestore ile geliştirilen mor-siyah sosyal sohbet uygulamasıdır.

## Şu anki kapsam

- E-posta/şifre ile Firebase Authentication.
- Altı sekmeli ana gezinme: Gruplar, Kanallar, Arama, Odalar, Mesajlar ve Profil.
- Gerçek Firestore kullanıcı profilleri, kullanıcı arama, arkadaşlık istekleri ve bire bir mesajlaşma.
- Kullanıcıların açtığı normal/özel odalar; oda sahibi otomatik üye olur.
- Oda kapasitesi 3 veya 4 kişi; oda içi metin sohbeti ve üyelik.
- Android debug APK derlemesi GitHub Actions üzerinden alınabilir.

**Henüz tamamlanmayanlar:** Gruplar ve Kanallar ekranları gerçek backend akışlarına bağlı değildir. LiveKit ses aktarımı, sunucu tarafı süre/günlük hak yönetimi, hediyeler, cüzdan işlemleri, Plus satın alma ve kapsamlı moderasyon tamamlanmış değildir. Bu depo şu aşamada Google Play'e hazır final ürün olarak değerlendirilmemelidir.

## Firebase kurulumu

Bu depo `.firebaserc` üzerinden `alpha-86532` projesini hedefler. Firebase Console > Firestore Database > Rules bölümünde `firestore.rules` içeriğini yayımlayın. İndeksler için Firebase CLI kullanın:

```bash
firebase deploy --only firestore:rules,firestore:indexes
```

Komutu çalıştıran bilgisayarda Firebase CLI kurulu olmalı ve `firebase login` ile `alpha-86532` projesine erişim verilmiş olmalıdır. Bu kurallar yayımlanmadan uygulamadaki oda oluşturma, katılma ve sohbet işlemleri `PERMISSION_DENIED` verebilir.

## Android APK

GitHub Actions > **ALPHA Android build and backend checks** iş akışında başarılı çalışmayı açın. **ALPHA-debug-apk** artifact'ini indirip Android cihazınıza kurabilirsiniz. Debug APK test içindir; Play Store yayını için imzalı release AAB, gizlilik/izin kontrolleri ve gerçek cihaz testleri ayrıca tamamlanmalıdır.

## Lisans ve üçüncü taraf kod

ALPHA'nın mevcut Kotlin kodu bu depoda tutulur. Harici açık kaynak bileşenleri eklenirken ilgili lisans ve atıf koşulları korunmalıdır.
