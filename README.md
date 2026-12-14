# Symbiote Mod — Minecraft 1.20.1 (Forge + GeckoLib 4)

## `.jar` Dosyasını Oluşturmanın 2 Kolay Yolu

### Yöntem 1: Windows'ta Tek Tıkla Derleme (`BUILD_MOD_WIN.bat`)
1. Bilgisayarınızda **Java 17 (JDK 17)** kurulu olduğundan emin olun (`https://adoptium.net/temurin/releases/?version=17`).
2. Klasördeki **`BUILD_MOD_WIN.bat`** dosyasına çift tıklayın. Gradle otomatik indirilir ve derleme bitince `cikti/` klasöründe `symbiotemod-1.0.0.jar` açılır.
3. Oluşan `symbiotemod-1.0.0.jar` dosyasını **GeckoLib 4.4.9** (`geckolib-forge-1.20.1-4.4.9.jar`) ile birlikte `.minecraft/mods` klasörüne atın.

### Yöntem 2: Bilgisayara Hiçbir Şey Kurmadan (GitHub Actions)
1. Bu klasördeki tüm dosyaları ücretsiz bir GitHub deposuna yükleyin (`.github/workflows/build-jar.yml` dahil).
2. GitHub'da **Actions** sekmesine girin; derleme tamamlandığında **Artifacts** altından `symbiotemod-1.20.1-forge-jar` dosyasını doğrudan `.jar` olarak indirin.

## Kontroller
- **G**: Symbiote Surge (Kostüm dönüşümü, hız & güç artışı)
- **Sol Tık**: 3'lü Kombo Yumruk + Koldan Fırlayan Dokunaçlar (Symbiote aktifken)
- **C**: Symbiote Strike (Çoklu delici dokunaç saldırısı)
- **V**: Symbiote Grab (Hedefi dokunaçla kaldırıp fırlatma)
- **B**: Symbiote Slam (Zıplayıp yere vurarak alan hasarı)
