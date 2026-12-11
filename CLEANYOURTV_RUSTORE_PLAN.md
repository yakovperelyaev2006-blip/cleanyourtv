# CleanYourTV → Rustore Release Plan

## 📦 Project Overview
Transform CleanYourTV launcher into a fully-featured, user-configurable app for Rustore (Russian app store) with:
- Complete remote-controlled settings UI
- Weather integration with location detection
- Signed release APK/AAB for distribution
- Full Russian localization + privacy policy

## 🎯 Current State Analysis

### What Exists (CleanYourTV launcher)
- **MinSdk 26** (Android 8.0+), ~609 KB APK
- **Java** (no Kotlin), AndroidX RecyclerView + DynamicAnimation
- **Settings**: columns (4-7), rows below dock (0-3), dock opacity (30-100%), clock format (12/24/system), animations, advanced effects, wallpaper picker, open-on-start app
- **Themes**: 35+ themes via `config.json` overlay pushed by `tools/theme.sh`
- **Features**: Dock row, glass highlight, ambient glow, cinematic shelf, app library, module cards, clock screensaver, F1/race weekend panel, game day add-on
- **Remote keys**: HomeKeyService, InputKeyService (accessibility services)
- **Build**: Gradle, debug-signed, requires JDK 17-22 + Android SDK 34

### What's Missing for Public Release
| Feature | Status | Effort |
|---------|--------|--------|
| **Full Settings UI** | Basic (6 options) | 🔴 High - Complete rewrite |
| **Weather/Location** | ❌ None | 🔴 High - New module |
| **Dock Visual Editor** | Reorder only | 🟡 Medium - New UI |
| **Time/Date Formats** | 12/24 only | 🟢 Low - Extend existing |
| **Release Signing** | Debug key | 🟢 Medium - Keystore + CI |
| **Rustore Assets** | ❌ None | 🟡 Medium - Design + Legal |
| **Distribution Model** | ADB + disable stock | 🔴 High - Store-compliant flow |
| **Privacy Policy** | ❌ None | 🟢 Medium - Legal template |
| **Russian Localization** | Partial (36 langs) | 🟢 Low - Verify completeness |

## 🏗 Implementation Roadmap

### Phase 1: Settings UI Overhaul (Week 1-2)
**Goal**: Full remote-navigable settings covering all user needs

#### 1.1 New Settings Architecture
```
SettingsActivity (Leanback PreferenceFragmentCompat)
├── AppearanceCategory
│   ├── ThemePreference (Grid of 35+ themes + custom)
│   ├── WallpaperPreference (Gallery + Custom photos + Dim)
│   ├── DockStylePreference (Glass/Solid/Transparent, opacity 30-100%)
│   └── FontScalePreference (0.85x - 1.25x)
├── DockCategory
│   ├── DockAppsPreference (Visual picker: installed apps → dock slots)
│   ├── DockSlotsPreference (4-7 slots)
│   ├── DockAutoFillPreference (On/Off)
│   └── DockOrderPreference (Drag-drop with remote)
├── TimeDateCategory
│   ├── ClockFormatPreference (System/12h/24h)
│   ├── ShowSecondsPreference (On/Off)
│   ├── DateFormatPreference (dd.MM / MM.dd / EEEE / Custom)
│   ├── TimeZonePreference (Auto/Manual + search)
│   └── NtpServerPreference (Default/Custom)
├── WeatherCategory
│   ├── WeatherProviderPreference (Off/OpenWeatherMap/Yandex)
│   ├── ApiKeyPreference (Text input + QR scan hint)
│   ├── LocationPreference (GPS/Network/Manual city search)
│   ├── UnitsPreference (Metric/Imperial)
│   ├── UpdateIntervalPreference (15/30/60/120 min)
│   └── ShowOnHomePreference (Top bar / Clock screensaver / Both)
├── NavigationCategory
│   ├── FocusSpeedPreference (Normal/Fast/Slow)
│   ├── FocusOvershootPreference (On/Off)
│   ├── KeyRepeatDelayPreference (ms)
│   ├── KeyRepeatRatePreference (ms)
│   ├── QuickAccessButtonsPreference (Input/Settings/Apps mapping)
│   └── AccessibilityServicesPreference (HomeKey/InputKey status)
├── AppsCategory
│   ├── AppLibraryPreference (On/Off)
│   ├── HiddenAppsPreference (Multi-select list)
│   ├── SortOrderPreference (A-Z / Recent / Custom)
│   ├── AutoAddNewAppsPreference (On/Off)
│   └── ModuleCardsPreference (On/Off + per-card toggle)
└── SystemCategory
    ├── LanguagePreference (36 languages)
    ├── BackupSettingsPreference (Export/Import JSON)
    ├── ResetToThemePreference (Current theme defaults)
    ├── FactoryResetPreference (All settings)
    ├── AboutPreference (Version, Licenses, Privacy Policy)
    └── ChangeHomePreference (System Home picker)
```

#### 1.2 Technical Implementation
- Migrate to **AndroidX Preference + Leanback** (`PreferenceFragmentCompat` + `BaseLeanbackPreferenceFragment`)
- Custom `Preference` subclasses for complex inputs (city search, API key, dock editor)
- **Remote navigation**: DPAD Up/Down/Left/Right + OK + Back
- **State persistence**: `SharedPreferences` + `SettingsRevision` for Home rebuild trigger
- **Dynamic visibility**: Hide/show prefs based on other settings (e.g., weather settings only when provider ≠ Off)

### Phase 2: Weather & Location Module (Week 2-3)

#### 2.1 WeatherProvider Interface
```java
interface WeatherProvider {
    String getName();           // "OpenWeatherMap", "Yandex"
    String getBaseUrl();        // API endpoint
    boolean requiresApiKey();
    WeatherResponse fetch(String location, String apiKey, String units, String lang);
    String getAttribution();    // Legal attribution text
}
```

#### 2.2 Providers
| Provider | Free Tier | API Key | Russia Coverage | Attribution |
|----------|-----------|---------|-----------------|-------------|
| **OpenWeatherMap** | 1000 calls/day | Required | Good | "Weather data by OpenWeatherMap" |
| **Яндекс Погода** | 1000 calls/day | Required | Excellent | "Погода по данным Яндекса" |
| **WeatherAPI.com** | 1M calls/mo | Required | Good | "Weather by WeatherAPI" |

#### 2.3 Location Detection
```java
enum LocationSource { GPS, NETWORK, MANUAL }
class LocationManager {
    LocationSource source;
    String manualCity;        // User-typed city name
    double lat, lon;          // From GPS/Network
    String timezone;          // From location
    
    void startLocationUpdates();
    void stopLocationUpdates();
    void searchCity(String query, Callback<List<City>>);  // Geocoding API
}
```

#### 2.4 Background Updates
- **WorkManager** periodic worker (15-120 min, user-configurable)
- **Cache**: Room database (last 7 days) + SharedPreferences (current)
- **UI**: Weather widget in top bar (temp + icon) + detailed in ClockDream
- **Offline**: Show cached data with timestamp

### Phase 3: Release Build & Signing (Week 3)

#### 3.1 Gradle Migration (Groovy → Kotlin DSL)
```kotlin
// build.gradle.kts
android {
    namespace = "com.gathin.tvhome"
    compileSdk = 34
    
    defaultConfig {
        applicationId = "com.gathin.tvhome"
        minSdk = 26
        targetSdk = 34
        versionCode = 400  // 4.0.0
        versionName = "4.0.0"
        // Flavor-specific applicationId for stores
    }
    
    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_PATH") ?: "keystore/release.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS") ?: "release"
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }
    
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }
    
    flavorDimensions += "store"
    productFlavors {
        create("rustore") {
            dimension = "store"
            applicationId = "com.gathin.tvhome.rustore"
            versionNameSuffix = "-rustore"
        }
        create("googleplay") {
            dimension = "store"
            applicationId = "com.gathin.tvhome"
        }
        create("github") {
            dimension = "store"
            applicationId = "com.gathin.tvhome.github"
            versionNameSuffix = "-github"
        }
    }
    
    bundle {
        language { enableSplit = true }
        density { enableSplit = true }
        abi { enableSplit = true }
    }
}
```

#### 3.2 Keystore Generation
```bash
keytool -genkeypair -v \
  -keystore keystore/release.jks \
  -alias release \
  -keyalg RSA -keysize 2048 \
  -validity 10000 \
  -storepass $KEYSTORE_PASSWORD \
  -keypass $KEY_PASSWORD \
  -dname "CN=CleanYourTV, OU=TV, O=Gathin, L=Moscow, ST=Moscow, C=RU"
```

#### 3.3 CI/CD (GitHub Actions)
```yaml
# .github/workflows/release.yml
on:
  push:
    tags: ['v*']
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: 'temurin', java-version: '17' }
      - uses: android-actions/setup-android@v3
        with: { api-level: 34, ndk-version: 'r26c' }
      - name: Build AAB
        run: ./gradlew bundleRustoreRelease bundleGoogleplayRelease
        env:
          KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
          KEY_PASSWORD: ${{ secrets.KEY_PASSWORD }}
          KEY_ALIAS: ${{ secrets.KEY_ALIAS }}
          KEYSTORE_BASE64: ${{ secrets.KEYSTORE_BASE64 }}
      - name: Upload artifacts
        uses: actions/upload-artifact@v4
        with:
          name: release-aabs
          path: launcher/app/build/outputs/bundle/*Release/*.aab
```

### Phase 4: Rustore Publishing Assets (Week 3-4)

#### 4.1 Required Assets
| Asset | Spec | Status |
|-------|------|--------|
| **App Icon** | 512×512 PNG, no transparency | 🟡 Need design |
| **Feature Graphic** | 1024×500 PNG/JPG | 🟡 Need design |
| **Screenshots (TV)** | 1920×1080, 5-8 pcs | 🟡 Capture from device |
| **Screenshots (Phone)** | 1080×1920, 3-5 pcs | 🟢 Can reuse |
| **Privacy Policy (RU)** | HTML, hosted URL | 🔴 **Legal required** |
| **Privacy Policy (EN)** | HTML, hosted URL | 🟢 Template |
| **Short Description (RU)** | ≤80 chars | 🟢 Draft |
| **Full Description (RU)** | ≤4000 chars | 🟢 Draft |
| **Category** | "Персонализация" / "Инструменты" | 🟢 Clear |
| **Age Rating** | 3+ (no ads, no tracking) | 🟢 Clear |

#### 4.2 Privacy Policy (Russian) - Key Points
```
1. Какие данные собираем:
   - Настройки лаунчера (локально на устройстве)
   - Город для погоды (если включено, передается в API погоды)
   - Никаких персональных данных, рекламных ID, аналитики

2. Передача третьим лицам:
   - Только API погоды (OpenWeatherMap/Яндекс) при явном включении
   - Никаких рекламных сетей, трекеров, аналитики

3. Права пользователя:
   - Полное удаление данных: очистка данных приложения в настройках TV
   - Отказ от погоды: отключение в настройках лаунчера
   - Экспорт/импорт настроек

4. Доступы:
   - ACCESS_FINE_LOCATION: только для автоопределения города (опционально)
   - ACCESS_NETWORK_STATE / INTERNET: только для погоды и проверки обновлений
   - BIND_ACCESSIBILITY_SERVICE: для кнопок пульта (опционально)
   - WRITE_SECURE_SETTINGS: для восстановления сервисов после force-stop (опционально)

5. Соответствие 152-ФЗ: Данные не выходят за пределы РФ при использовании Яндекс Погоды
```

#### 4.3 Descriptions (RU)
**Краткое (≤80 симв.)**:
> Чистый домашний экран для Android TV: док, погода, темы, без рекламы и трекинга.

**Полное (≤4000 симв.)**:
> CleanYourTV — это лаунчер в стиле Apple TV для Android TV и Google TV.
> 
> **Главные фишки:**
> • Док из 4-7 любимых приложений внизу экрана
> • Сетка всех приложений с стеклянной подсветкой фокуса
> • Погода на главном экране и в скринсейвере (OpenWeatherMap / Яндекс)
> • 35+ тем: авроза, монохром, сезонные, свои фото на фоне
> • Библиотека приложений: добавляйте/убирайте с Home одним нажатием
> • Настройка всего через пульт: никаких компьютеров и ADB
> • Часы, дата, приветствие, статистика системы (CPU/RAM/Storage)
> • Скринсейвер с часами и дрейфом (защита от выгорания)
> • Поддержка кнопок пульта: Input, Settings, Apps, цифры, цветные
> • Модульные карточки: сторонние приложения показывают виджеты на Home
> 
> **Приватность:**
> ✅ Никакой рекламы и трекинга
> ✅ Никакой аналитики
> ✅ Все настройки только на вашем телевизоре
> ✅ Погода — только по вашему согласию
> ✅ Открытый код (MIT), проверен сообществом
> 
> **Требования:** Android TV 8.0+ (API 26), ~1 GB RAM
> 
> Установите, нажмите Home на пульте → выберите CleanYourTV → настройте под себя!

### Phase 5: Distribution Model for Stores (Critical!)

#### 5.1 The Problem
Current CleanYourTV **requires ADB** to:
1. Build & install APK
2. Disable stock launcher (`pm disable-user`)
3. Set as default Home (`cmd package set-home-activity`)

**Stores (Rustore/Google Play) FORBID**:
- `pm disable-user` (requires `WRITE_SECURE_SETTINGS` + system privileges)
- Silent launcher takeover
- Accessibility services without user consent flow

#### 5.2 Solution: Store-Compliant Flow
```
1. User installs from Rustore → App appears in launcher list
2. First launch → Onboarding Activity (Leanback, remote-friendly)
   ├─ "Welcome! Press Home on remote to choose CleanYourTV"
   ├─ System Home picker appears (Android standard)
   ├─ User selects CleanYourTV → "Always" / "Just once"
   ├─ If "Always": We become default Home ✅
   ├─ If stock launcher was disabled by user before: 
   │   → Show "Enable stock launcher" button (opens App Info)
3. Onboarding completes → MainActivity starts
4. Settings available via: Hold OK on Settings tile → "Launcher settings"
```

#### 5.3 Implementation Changes
```java
// OnboardingActivity.java
public class OnboardingActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Check if we're already default Home
        if (isDefaultHome()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        
        // Show onboarding UI
        setContentView(R.layout.activity_onboarding);
        findViewById(R.id.btnChooseHome).setOnClickListener(v -> {
            // Launch system Home picker
            Intent intent = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });
        
        findViewById(R.id.btnEnableStock).setOnClickListener(v -> {
            // Open stock launcher App Info (user must enable manually)
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.parse("package:" + getStockLauncherPackage()));
            startActivity(intent);
        });
    }
    
    private boolean isDefaultHome() {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo ri = getPackageManager().resolveActivity(home, 0);
        return ri != null && getPackageName().equals(ri.activityInfo.packageName);
    }
}
```

**Manifest changes**:
```xml
<!-- Add Onboarding as LAUNCHER entry point (shown in app drawer) -->
<activity
    android:name=".OnboardingActivity"
    android:exported="true"
    android:excludeFromRecents="true"
    android:theme="@style/Theme.TvHome.Onboarding">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity>

<!-- MainActivity stays HOME + LEANBACK_LAUNCHER -->
<activity
    android:name=".MainActivity"
    android:exported="true"
    ...>
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.HOME" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.LEANBACK_LAUNCHER" />
    </intent-filter>
</activity>
```

### Phase 6: Testing & Release (Week 4)

#### 6.1 Test Matrix
| Device Type | Brands | Test Focus |
|-------------|--------|------------|
| **Android TV 8-9** | Xiaomi Mi Box, Nvidia Shield | Legacy API, leanback |
| **Android TV 10-11** | Sony BRAVIA, Philips, TCL | Permissions, Home picker |
| **Google TV 12-14** | Chromecast GTV, Xiaomi TV Stick 4K | setupwraith, launcherx |
| **China-market** | Xiaomi/Redmi HyperOS, TCL, Hisense | Allowlist (com.ts.launcher), CVTE |
| **Projectors** | XGIMI, Dangbei, Wanbo | Aspect ratio, input switching |

#### 6.2 Automated Tests
```bash
# Unit tests (JVM)
./gradlew test

# Connected tests (on device/emulator)
./gradlew connectedAndroidTest

# Benchmarks (tools/bench.py)
TV_HOST=192.168.1.xxx python tools/bench.py

# Trace analysis (tools/trace.py)
TV_HOST=192.168.1.xxx python tools/trace.py
```

#### 6.3 Release Checklist
- [ ] All ProGuard rules tested (no crashes on minify)
- [ ] APK size < 5 MB (target ~1 MB)
- [ ] Cold start < 800 ms on 1 GB RAM device
- [ ] Memory usage < 80 MB idle
- [ ] No ANR on remote key spam
- [ ] Accessibility services bind correctly after force-stop
- [ ] Weather updates work on Wi-Fi/Ethernet/VPN
- [ ] Location permission rationale shown correctly
- [ ] Privacy policy accessible from Settings & Play Console
- [ ] Signed AAB uploaded to Rustore Console
- [ ] Rustore moderation passed (usually 1-3 days)

## 📁 File Structure Changes

```
launcher/
├── app/
│   ├── src/main/
│   │   ├── java/com/gathin/tvhome/
│   │   │   ├── settings/                    ← NEW PACKAGE
│   │   │   │   ├── SettingsActivity.java
│   │   │   │   ├── preferences/
│   │   │   │   │   ├── ThemePreference.java
│   │   │   │   │   ├── DockEditorPreference.java
│   │   │   │   │   ├── CitySearchPreference.java
│   │   │   │   │   ├── ApiKeyPreference.java
│   │   │   │   │   └── ...
│   │   │   │   ├── fragments/
│   │   │   │   │   ├── AppearanceFragment.java
│   │   │   │   │   ├── DockFragment.java
│   │   │   │   │   ├── TimeDateFragment.java
│   │   │   │   │   ├── WeatherFragment.java
│   │   │   │   │   ├── NavigationFragment.java
│   │   │   │   │   ├── AppsFragment.java
│   │   │   │   │   └── SystemFragment.java
│   │   │   │   └── OnboardingActivity.java
│   │   │   ├── weather/                     ← NEW PACKAGE
│   │   │   │   ├── WeatherManager.java
│   │   │   │   ├── provider/
│   │   │   │   │   ├── WeatherProvider.java
│   │   │   │   │   ├── OpenWeatherMapProvider.java
│   │   │   │   │   └── YandexWeatherProvider.java
│   │   │   │   ├── LocationManager.java
│   │   │   │   ├── WeatherUpdaterWorker.java
│   │   │   │   └── WeatherDatabase.java (Room)
│   │   │   ├── OnboardingActivity.java
│   │   │   └── (existing files...)
│   │   ├── res/
│   │   │   ├── layout/
│   │   │   │   ├── activity_onboarding.xml
│   │   │   │   ├── activity_settings.xml (Leanback)
│   │   │   │   ├── pref_theme_grid.xml
│   │   │   │   ├── pref_dock_editor.xml
│   │   │   │   └── ...
│   │   │   ├── xml/
│   │   │   │   ├── preferences_appearance.xml
│   │   │   │   ├── preferences_dock.xml
│   │   │   │   ├── preferences_weather.xml
│   │   │   │   └── ...
│   │   │   ├── values/
│   │   │   │   ├── strings_settings.xml
│   │   │   │   ├── strings_weather.xml
│   │   │   │   └── ...
│   │   │   └── drawable/ (new icons for settings)
│   │   └── AndroidManifest.xml (updated)
│   ├── build.gradle.kts (migrated)
│   └── proguard-rules.pro (updated)
├── keystore/ (gitignored)
│   └── release.jks
├── .github/workflows/release.yml
├── PRIVACY_POLICY_RU.html
├── PRIVACY_POLICY_EN.html
└── rustore_assets/
    ├── icon_512.png
    ├── feature_graphic.png
    ├── screenshots_tv/
    └── descriptions_ru.txt
```

## 💰 Cost Estimate

| Item | Cost | Notes |
|------|------|-------|
| **Developer time** | ~80-120 hrs | Phases 1-4 |
| **Keystore/Keys** | Free | Self-generated |
| **Weather API** | Free tier | OpenWeatherMap 1000/day |
| **Rustore registration** | Free | Russian legal entity or individual |
| **Privacy policy legal review** | 5-15k RUB | Optional, template may suffice |
| **Design (icon, feature graphic)** | 5-20k RUB | Can DIY with Figma |
| **Testing devices** | 0-50k RUB | Use existing + cloud (Firebase Test Lab) |
| **GitHub Actions** | Free | 2000 min/month on public repos |
| **Total** | **10-50k RUB** | Mostly optional design/legal |

## 🔄 GitHub Actions: Build in Cloud, Download APK

### How it works for YOU (no powerful PC needed):
```
1. You push code → GitHub
2. GitHub Actions builds APK/AAB in cloud (Ubuntu + JDK 17 + Android SDK)
3. Build artifacts uploaded → You get DOWNLOAD LINK
4. You install on TV via ADB or send to friend
```

### Workflow: `.github/workflows/build-and-release.yml`
```yaml
name: Build & Release APK

on:
  push:
    branches: [main, rustore-release]
    tags: ['v*']
  workflow_dispatch:  # Manual trigger from GitHub UI!

jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 30
    
    steps:
      - name: Checkout code
        uses: actions/checkout@v4
        with:
          submodules: recursive
      
      - name: Setup JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'
          cache: 'gradle'
      
      - name: Setup Android SDK
        uses: android-actions/setup-android@v3
        with:
          api-level: 34
          ndk-version: 'r26c'
          cmdline-tools-version: 'latest'
      
      - name: Cache Gradle
        uses: actions/cache@v4
        with:
          path: |
            ~/.gradle/caches
            ~/.gradle/wrapper
          key: gradle-${{ runner.os }}-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
      
      - name: Make gradlew executable
        run: chmod +x launcher/gradlew
      
      - name: Create local.properties
        run: |
          echo "sdk.dir=${ANDROID_HOME}" > launcher/local.properties
      
      - name: Build Debug APK (for testing)
        run: |
          cd launcher
          ./gradlew assembleDebug --console=plain
      
      - name: Build Release APK (signed)
        if: github.event_name == 'push' && startsWith(github.ref, 'refs/tags/')
        env:
          KEYSTORE_BASE64: ${{ secrets.KEYSTORE_BASE64 }}
          KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
          KEY_ALIAS: ${{ secrets.KEY_ALIAS }}
          KEY_PASSWORD: ${{ secrets.KEY_PASSWORD }}
        run: |
          echo "$KEYSTORE_BASE64" | base64 -d > keystore/release.jks
          cd launcher
          ./gradlew assembleRelease --console=plain
      
      - name: Build Release AAB (for stores)
        if: github.event_name == 'push' && startsWith(github.ref, 'refs/tags/')
        env:
          KEYSTORE_BASE64: ${{ secrets.KEYSTORE_BASE64 }}
          KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
          KEY_ALIAS: ${{ secrets.KEY_ALIAS }}
          KEY_PASSWORD: ${{ secrets.KEY_PASSWORD }}
        run: |
          echo "$KEYSTORE_BASE64" | base64 -d > keystore/release.jks
          cd launcher
          ./gradlew bundleRelease --console=plain
      
      - name: Upload Debug APK (every build)
        uses: actions/upload-artifact@v4
        with:
          name: clean-yourtv-debug-apk
          path: launcher/app/build/outputs/apk/debug/app-debug.apk
          retention-days: 7
      
      - name: Upload Release APK (tags only)
        if: github.event_name == 'push' && startsWith(github.ref, 'refs/tags/')
        uses: actions/upload-artifact@v4
        with:
          name: clean-yourtv-release-apk
          path: launcher/app/build/outputs/apk/release/app-release.apk
          retention-days: 30
      
      - name: Upload Release AAB (tags only)
        if: github.event_name == 'push' && startsWith(github.ref, 'refs/tags/')
        uses: actions/upload-artifact@v4
        with:
          name: clean-yourtv-release-aab
          path: launcher/app/build/outputs/bundle/release/app-release.aab
          retention-days: 30
      
      - name: Create GitHub Release (tags only)
        if: github.event_name == 'push' && startsWith(github.ref, 'refs/tags/')
        uses: softprops/action-gh-release@v1
        with:
          files: |
            launcher/app/build/outputs/apk/release/app-release.apk
            launcher/app/build/outputs/bundle/release/app-release.aab
          generate_release_notes: true
          draft: false
          prerelease: false
```

### How YOU get the APK:

#### Option 1: GitHub Actions Artifacts (every push)
1. Go to: `https://github.com/YOUR_USERNAME/cleanyourtv/actions`
2. Click latest workflow run (green checkmark)
3. Scroll to **Artifacts** → Download `clean-yourtv-debug-apk.zip`
4. Unzip → `app-debug.apk` → Install on TV

#### Option 2: GitHub Releases (tagged versions)
1. Go to: `https://github.com/YOUR_USERNAME/cleanyourtv/releases`
2. Latest release → Assets → Download `app-release.apk` or `app-release.aab`

#### Option 3: Manual trigger (build on demand)
1. Go to: `https://github.com/YOUR_USERNAME/cleanyourtv/actions/workflows/build-and-release.yml`
2. Click **"Run workflow"** → Select branch → **Run workflow**
3. Wait 5-10 min → Download from Artifacts

### For your friend (no GitHub account needed):
- You download APK → Send via Telegram/Email/Cloud
- Or: GitHub Release assets are **public URLs** - just share the direct link:
  `https://github.com/YOUR_USERNAME/cleanyourtv/releases/download/v4.0.0/app-release.apk`

## 🛠 One-time Setup (5 minutes)

### 1. Fork & Clone
```bash
# On your PC (or just use GitHub web UI)
gh repo fork Gathin23/cleanyourtv --clone
cd cleanyourtv
git checkout -b rustore-release
```

### 2. Generate Keystore (one time)
```bash
# Run locally ONCE, then upload to GitHub Secrets
keytool -genkeypair -v \
  -keystore keystore/release.jks \
  -alias release \
  -keyalg RSA -keysize 2048 \
  -validity 10000 \
  -storepass "YOUR_STRONG_PASSWORD" \
  -keypass "YOUR_STRONG_PASSWORD" \
  -dname "CN=CleanYourTV, OU=TV, O=Gathin, L=Moscow, ST=Moscow, C=RU"

# Convert to base64 for GitHub Secrets
base64 -w 0 keystore/release.jks
# Copy output → GitHub Settings → Secrets → KEYSTORE_BASE64
```

### 3. Add GitHub Secrets
Go to: `https://github.com/YOUR_USERNAME/cleanyourtv/settings/secrets/actions`

| Secret Name | Value |
|-------------|-------|
| `KEYSTORE_BASE64` | Base64 output from above |
| `KEYSTORE_PASSWORD` | `YOUR_STRONG_PASSWORD` |
| `KEY_ALIAS` | `release` |
| `KEY_PASSWORD` | `YOUR_STRONG_PASSWORD` |

### 4. Enable Actions
- GitHub repo → **Actions** tab → "I understand my workflows, go ahead and enable them"

### 5. Push & Test
```bash
git add .github/workflows/build-and-release.yml
git commit -m "ci: add GitHub Actions build workflow"
git push origin rustore-release
```

→ Watch: `https://github.com/YOUR_USERNAME/cleanyourtv/actions`
→ Download APK from Artifacts when green ✅

## 📱 Install on TV (once you have APK)

### Via ADB (if you set it up):
```bash
adb install -r app-debug.apk
# On TV: press Home → choose CleanYourTV → "Always"
```

### Via "Send files to TV" app (no ADB):
1. Install "Send files to TV" on phone + TV
2. Send APK from phone to TV
3. Open on TV → Install

### Via USB flash drive:
1. Copy APK to FAT32 USB
2. Plug into TV
3. File manager → Install

---

**Result**: You push code → GitHub builds → You get APK link → Install on any TV. No JDK, no Android SDK, no Gradle on your PC. Everything in cloud.

## 🚀 Next Steps (Immediate)

1. **Fork repo** → Create `rustore-release` branch
2. **Migrate to Gradle KTS** + add flavor dimensions
3. **Create keystore** + GitHub secrets
4. **Build Settings UI** (Phase 1) - start with Appearance + Dock fragments
5. **Add Weather module** (Phase 2) - OpenWeatherMap first
6. **Implement Onboarding** (Phase 5) - critical for store compliance
7. **Generate assets** + Privacy Policy
8. **CI/CD pipeline** → Auto-build on tag push
9. **Internal testing** → Firebase Test Lab + physical devices
10. **Rustore submission** → Monitor moderation

---

## 🤝 Collaboration Notes

- **MIT License** allows commercial use, modification, distribution
- **Attribution**: Keep "CleanYourTV by Gathin" in About screen
- **Upstream sync**: Regular merges from `Gathin23/cleanyourtv/main`
- **Community**: Discussions in GitHub Discussions / Telegram

---

*Document created: 2026-12-12*
*Target: Rustore release v4.0.0 "Perun" (Q1 2027)*