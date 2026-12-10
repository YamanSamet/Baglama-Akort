<div align="center">
  <img src="assets/baglama-icon.png" width="144" alt="Bağlama Akort uygulama ikonu">
  <h1>Bağlama Akort</h1>
  <p><strong>Bağlamanın sesini gör. Doğru notayı duy.</strong></p>
  <p>Türkçe notalar, anlık mikrofon ölçümü ve kesintisiz örnek seslerle sade bir Android akort deneyimi.</p>
  <p>
    <img alt="Sürüm 1.3.1" src="https://img.shields.io/badge/s%C3%BCr%C3%BCm-1.3.1-47679F">
    <img alt="Android 8.0 ve üzeri" src="https://img.shields.io/badge/Android-8.0%2B-373940">
    <img alt="İnternetsiz çalışır" src="https://img.shields.io/badge/%C3%A7al%C4%B1%C5%9Fma-%C3%A7evrimd%C4%B1%C5%9F%C4%B1-373940">
  </p>
  <p>
    <a href="https://github.com/sametyamanxx/Baglama-Akort/releases/latest/download/Baglama-Akort.apk"><strong>Android APK’yı indir</strong></a>
    &nbsp;·&nbsp;
    <a href="https://github.com/sametyamanxx/Baglama-Akort/releases">Tüm sürümler</a>
    &nbsp;·&nbsp;
    <a href="https://github.com/sametyamanxx/Baglama-Akort/issues">Hata bildir</a>
  </p>
</div>

---

## Akort için gerekenler, fazlası değil

**Bağlama Akort**, bağlamanı belirli bir düzene zorlamadan akort etmene
yardımcı olur. Uygulamayı aç, telini çal ve notasını anında gör. İstersen
örnek notayı açıp bağlamanın sesini kulağınla karşılaştır.

Karışık menüler, zorunlu üyelik, reklam veya internet bağlantısı yok.

| Özellik | Ne sunar? |
| --- | --- |
| **Türkçe notalar** | Do, Re, Mi, Fa, Sol, La, Si ve diyezleri. |
| **Anlık akort** | Mikrofonla nota, gerçek frekans, oktav ve cent sapması ölçümü. |
| **Serbest akort** | Sabit bağlama düzeni veya tel grubu seçmeden kromatik ölçüm. |
| **Sesli karşılaştırma** | Seçtiğin örnek nota, sen kapatana kadar kesintisiz çalar. |
| **Standart referans** | Örnek sesler Do4–Si4 aralığında; La4 = 440 Hz. Oktav seçimi gerekmez. |
| **Otomatik dinleme** | Mikrofon izninden sonra uygulama açılınca ölçüm kendiliğinden başlar. |
| **Sade görünüm** | Sistemin açık/koyu temasına uyumlu beyaz, gri ve antrasit arayüz. |
| **Açık kalan ekran** | Uygulama ön plandayken ekran otomatik kapanmaz. |

## İndir ve kullan

1. **[Releases bölümünden güncel APK’yı indir.](https://github.com/sametyamanxx/Baglama-Akort/releases/latest)**
2. Android telefonunda `Baglama-Akort.apk` dosyasını aç.
3. Android isterse, dosyayı açtığın uygulamaya bu kaynaktan yükleme izni ver.
4. **Bağlama Akort** uygulamasını aç ve mikrofon iznini ver.
5. Sessiz bir ortamda tek bir teli çal; nota ve akort sapmasını izle.

**Gereksinim:** Android 8.0 veya üzeri, mikrofon.

### Mikrofonla akort

Uygulama açılınca dinlemeye başlar; ayrıca başlatma düğmesine basman gerekmez.
Ortadaki büyük yazı algılanan notayı, altındaki değer frekansı gösterir.
İbre, notaya göre ne kadar pes veya tiz kaldığını belirtir. Hedefe
**±3 cent** yaklaşıldığında gösterge mavi vurguyla görünür.

### Örnek nota sesini dinleme

Alttan yalnızca notayı seç ve **hoparlör simgesine** dokun.

- Sesin süre sınırı yoktur; **tekrar dokunana kadar çalar**.
- Çalma sırasında başka bir nota seçersen yeni notayla devam eder.
- Oktav ayarı yoktur; örnek notalar standart orta oktavdadır.
- Ses, telefonunun **medya ses düzeyini** kullanır.
- Mikrofon izni vermeden de izin penceresindeki **Sesle kullan** seçeneğiyle
  örnek sesleri dinleyebilirsin.

Örnek ses çalarken mikrofon geçici olarak durur; sesi kapattıktan 250 ms
sonra otomatik devam eder. Böylece telefonun hoparlörü yanlışlıkla
bağlamanın sesi gibi ölçülmez.

> Örnek sesin oktavı ile bağlamanın tel oktavı aynı olmak zorunda değildir.
> Bağlamanın boyuna ve tel takımına uygun akordu kullan; burguları yavaşça
> çevir ve telleri gereğinden fazla germe.

### Ekran ve arka plan davranışı

Uygulama ön plandayken ekran otomatik kapanmaz. Telefonun genel ekran
ayarları değiştirilmez ve güç düğmesiyle elle kilitleme engellenmez.
Uygulamadan çıkınca normal ekran zaman aşımı yeniden geçerli olur.

Arka plana geçildiğinde mikrofon ve örnek ses durur. Uygulamaya geri
döndüğünde mikrofon otomatik olarak yeniden dinler.

## Gizlilik

- Ses **cihaz üzerinde** işlenir; ses kaydı oluşturulmaz.
- İnternet izni veya sunucuya ses gönderimi yoktur.
- Reklam, analiz servisi ve hesap oluşturma yoktur.
- Ölçüm için yalnızca mikrofon izni gerekir.

## Geliştirme

Uygulama **Kotlin**, **Jetpack Compose** ve **Material 3** ile geliştirilmiştir.
Nota algılama, haricî bir ses servisi kullanmadan **YIN** algoritmasıyla yapılır.
Örnek sesler cihazda sentezlenir ve Android’in yerel ses oynatıcısıyla
kesintisiz döngüye alınır.

### Gerekenler

- JDK 17
- Android SDK 36 ve Build Tools 36.0.0
- Android Studio veya depodaki Gradle Wrapper

```bash
git clone https://github.com/sametyamanxx/Baglama-Akort.git
cd Baglama-Akort
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Windows’ta `./gradlew` yerine `.\gradlew.bat` kullanabilirsin.
SDK yolunu `ANDROID_HOME` ile veya kendi `local.properties` dosyanla belirt.
Standart derleme çıktısı:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Türkçe karakter içeren Windows klasörleri için geçici bir ASCII klasöründe
derleyip APK’yı `dist/` içine kopyalayan yardımcı komut:

```powershell
powershell -ExecutionPolicy Bypass -File tools/build-android.ps1 `
  -JavaHome "C:\path\to\jdk-17" `
  -AndroidSdk "C:\path\to\Android\Sdk"
```

`tools/bootstrap_android.py`, Windows için JDK ve Android SDK araçlarını
mevcut kurulumlara dokunmadan geçici araç klasörüne indirebilir.

### Test ve dağıtım notları

**1.3.1 için 23 birim testi başarıyla çalıştırılmıştır.** Testler nota ve
oktav hesabını, tüm kromatik notaları, gürültü/sessizlik elemeyi, ölçüm
yumuşatmasını, örnek seslerin frekansını, kesintisiz döngü geçişlerini ve
statik ses tamponunun doğru başlatılmasını kapsar. Android lint kontrolü
de çalıştırılmıştır.

Gerçek mikrofon doğruluğu telefonun donanımına ve ortam gürültüsüne bağlıdır.
Tüm cihazlarda ses çıkışı ve ekran davranışı doğrulanmış değildir.

Releases’teki mevcut APK **geliştirme anahtarıyla imzalıdır**; önceki
geliştirme sürümünün üzerine kurulabilir. Google Play dağıtımı için ayrı
bir yayın anahtarı gerekir. İmzalama anahtarları, yerel SDK ayarları ve
derleme önbellekleri depoya dahil edilmez.

## Sürümler ve geri bildirim

- [Güncel APK ve sürüm notları](https://github.com/sametyamanxx/Baglama-Akort/releases)
- [Değişiklik geçmişi](CHANGELOG.md)
- [Sorun bildir / öneri gönder](https://github.com/sametyamanxx/Baglama-Akort/issues)

Bir sorun bildirirken telefon modelini, Android sürümünü, uygulama sürümünü
ve sorunu tekrarlamak için izlediğin adımları yazabilirsin.

## İkon kaynağı

Uygulama ikonu gerçek bir bağlama fotoğrafından hazırlanmıştır.
Fotoğraf **JX Bardant** tarafından kamu malı olarak yayımlanmıştır;
kaynak ve yapılan düzenlemeler [assets/NOTICE.md](assets/NOTICE.md) dosyasındadır.
