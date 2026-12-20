# Abonem

**Abonem**, tüm dijital aboneliklerini, ücretsiz deneme sürelerini ve aylık/yıllık harcamalarını tek yerden takip etmeni sağlayan modern bir Android uygulamasıdır.

## Özellikler

- **Akıcı Liquid Glass Başlangıç Ekranı:** İlk açılışta dil, tema ve hesap modunu canlı önizleme ile seçme.
- **5 Dil Desteği:** Türkçe, İngilizce, Almanca, Fransızca ve İspanyolca (uygulama içinden anlık geçiş).
- **Aydınlık, Karanlık ve Sistem Teması:** Material Design 3 ile uyumlu dinamik tema geçişleri.
- **Bulut Senkronizasyonu ve Misafir Modu:**
  - **Google ile Giriş:** Cloud Firestore üzerinden tüm cihazlarda gerçek zamanlı senkronizasyon.
  - **Hesapsız Devam Et:** Room veritabanı ile tamamen cihaz içi yerel kullanım (istendiğinde Google hesabı bağlanarak yerel veriler buluta aktarılabilir).
- **Ücretsiz Deneme (Free Trial) Takibi:** 7/14/30 günlük hızlı deneme kısayolları, özel deneme rozetleri ve ücretlendirme başlamadan önce bildirim uyarıları.
- **İnteraktif Ödeme Takvimi:** Aylık takvim üzerinde renkli yenileme göstergeleri, gün bazlı detay görünümü ve ayın planlanan toplam ödeme özeti.
- **Harcama Analizi:** Kategori dağılımı grafiği, ödeme döngüsü özeti, aylık/yıllık/günlük ortalama maliyet ve bütçe takibi.
- **Akıllı Hatırlatıcılar:** Yenileme tarihinden 0, 1, 3 veya 7 gün önce yerel bildirim uyarıları.
- **Ana Ekran Widget'ı:** Aylık toplam harcamayı ve yaklaşan ilk 3 ödemeyi telefonun ana ekranında anlık görüntüleme.

## Kullanılan Teknolojiler

- **Dil:** Kotlin
- **Arayüz:** Jetpack Compose & Material Design 3
- **Mimari:** MVVM (`ViewModel`, `StateFlow`, Kotlin Coroutines & Flow)
- **Yerel Veritabanı:** Room (SQLite)
- **Bulut & Kimlik Doğrulama:** Firebase Authentication (Jetpack Credential Manager ile Google Sign-In) & Cloud Firestore
- **Widget & Bildirimler:** Android `AppWidgetProvider`, `AlarmManager`, `NotificationCompat`

## Kurulum

1. Depoyu klonlayın:
   ```bash
   git clone https://github.com/<kullanici-adin>/abonem.git
   ```
2. Projeyi **Android Studio** ile açın.
3. Bulut senkronizasyonu için kendi Firebase projenizden aldığınız `google-services.json` dosyasını `app/` klasörüne ekleyin (hesapsız yerel mod Firebase yapılandırması olmadan da çalışır).
4. Gradle senkronizasyonunu tamamlayıp bir Android cihazda veya emülatörde çalıştırın (`minSdk 24`).

## Firestore Güvenlik Kuralları

Kullanıcı verileri `/users/{userId}` ve `/users/{userId}/subscriptions/{subscriptionId}` yollarında kullanıcı bazlı izolasyonla saklanır. Güvenlik kuralları `firestore.rules` dosyasında yer alır ve yalnızca kimliği doğrulanmış hesap sahibinin kendi verilerine erişmesine izin verir.

## Lisans

Bu proje kişisel kullanım ve geliştirme amaçlı oluşturulmuştur.
