# Rustore Assets Preparation Guide

## 📋 Required Assets Checklist

| Asset | Specification | Status | Notes |
|-------|--------------|--------|-------|
| **App Icon** | 512×512 PNG, no transparency | ⬜ TODO | Design in Figma/Photoshop |
| **Feature Graphic** | 1024×500 PNG/JPG | ⬜ TODO | Promo banner for store listing |
| **TV Screenshots** | 1920×1080, 5-8 images | ⬜ TODO | Capture from device/emulator |
| **Phone Screenshots** | 1080×1920, 3-5 images | ⬜ TODO | For phone app listing |
| **Privacy Policy (RU)** | HTML, hosted URL | ✅ DONE | `PRIVACY_POLICY_RU.html` |
| **Privacy Policy (EN)** | HTML, hosted URL | ⬜ TODO | Translate RU version |
| **Short Description (RU)** | ≤80 chars | ⬜ TODO | See draft below |
| **Full Description (RU)** | ≤4000 chars | ⬜ TODO | See draft below |
| **Category** | "Персонализация" / "Инструменты" | ✅ Clear | |
| **Age Rating** | 3+ | ✅ Clear | No ads, no tracking |

---

## 🎨 Asset Creation Tips

### App Icon (512×512)
- **Style**: Clean, TV-friendly, recognizable at small sizes
- **Colors**: Dark background (#101419) with cyan accent (#00B4D8)
- **Elements**: Home icon + dock metaphor
- **Tools**: Figma (free), Photoshop, GIMP
- **Template**: Use Android Asset Studio → Launcher Icons

### Feature Graphic (1024×500)
- **Layout**: 
  - Left: App name + tagline
  - Center: Hero screenshot (TV home screen)
  - Right: Key features icons
- **Background**: Dark gradient matching app theme
- **Text**: "Чистый Home-экран для Android TV" + "Без рекламы • Погода • Темы"

### TV Screenshots (1920×1080) - Capture These:
1. **Main Home** - Dock + grid + glass focus + ambient glow
2. **App Library** - All apps view with checkmarks
3. **Settings - Appearance** - Theme picker, wallpaper
4. **Settings - Dock** - Visual dock editor
5. **Settings - Weather** - Provider selection, location
6. **Clock Screensaver** - Drifting clock with glow
7. **Inputs Menu** - HDMI ports with connection state
8. **Module Cards** - Weather card, media card example

### Phone Screenshots (1080×1920)
- Same as TV but portrait orientation
- Focus on onboarding flow and settings

---

## 📝 Description Drafts (Russian)

### Short Description (≤80 chars)
```
Чистый Home-экран для Android TV: док, погода, темы, без рекламы и трекинга.
```
**Length**: 76 chars ✅

### Full Description (≤4000 chars)

```
CleanYourTV — это лаунчер в стиле Apple TV для Android TV и Google TV.

🏠 ГЛАВНЫЙ ЭКРАН КАК В APPLE TV
• Док из 4-7 любимых приложений внизу экрана
• Сетка всех приложений со стеклянной подсветкой фокуса
• Ambient glow — цвет подсветки меняется под активное приложение
• Кинематографическая верхняя полка (cinematic shelf) с артворком

☁️ ПОГОДА НА ГЛАВНОМ ЭКРАНЕ
• OpenWeatherMap, Яндекс Погода или WeatherAPI.com
• Автоопределение города по GPS/сети или ручной поиск
• Метрические (°C, м/с) или имперские (°F, mph) единицы
• Обновление каждые 15–120 минут (настраивается)
• Показ на главном экране и/или в скринсейвере

🎨 35+ ТЕМ И СВОИ ОБОИ
• Авроза, монохром, полуночный, закат, лес, океан и др.
• Сезонные: Хэллоуин, Дивали, Рождество, Новый год
• Свои фото: ротация каждую минуту, затемнение, градиенты
• Док как фростовое стекло (прозрачность 30–100%)

📱 БИБЛИОТЕКА ПРИЛОЖЕНИЙ
• Все установленные приложения в одном месте
• Добавить/убрать с Home одним нажатием OK
• Скрыть системные и ненужные приложения
• Сортировка: А–Я, по использованию, ручная

⚙️ НАСТРОЙКА ВСЕГО ЧЕРЕЗ ПУЛЬТ
• Колонки (4–7), ряды под доком (0–3)
• Формат часов (12/24/система), секунды, формат даты
• Скорость фокуса, эффект «пружины», повтор клавиш
• Быстрые кнопки: Input, Settings, Apps, цветные кнопки
• Службы специальных возможностей (HomeKey, InputKey)

🕐 СКРИНСЕЙВЕР С ЧАСАМИ
• Дрейфующие часы (защита от выгорания OLED)
• Погода, дата, приветствие
• Фон: чёрный, обои темы или свои фото

🔌 УПРАВЛЕНИЕ ВХОДАМИ
• HDMI порты с названиями из настроек ТВ
• Статус подключения (CEC)
• AV, Live TV, быстрый переключатель

🧩 МОДУЛЬНЫЕ КАРТОЧКИ
• Сторонние приложения показывают виджеты на Home
• Погода, календарь, медиа-плееры
• Вы решаете: показывать или скрыть

🔒 ПРИВАТНОСТЬ И БЕЗОПАСНОСТЬ
✅ Никакой рекламы и трекинга
✅ Никакой аналитики (Firebase, GA, Яндекс.Метрика)
✅ Все настройки только на вашем телевизоре
✅ Погода — только по вашему согласию (API ключ)
✅ Открытый код (MIT), проверен сообществом
✅ Соответствует 152-ФЗ (при использовании Яндекс Погоды)

📋 ТРЕБОВАНИЯ
• Android TV 8.0+ (API 26)
• ~1 GB RAM
• Для погоды: интернет + API ключ (бесплатно)

🔧 УСТАНОВКА
1. Установите приложение из RuStore
2. Откройте → нажмите «Выбрать Home»
3. В системном окне выберите CleanYourTV → «Всегда»
4. Удерживайте OK на плитке Настроек → настройте под себя

💬 ПОДДЕРЖКА
• GitHub: github.com/Gathin23/cleanyourtv
• Email: hello@itsgathin.com
• Политика конфиденциальности: в приложении и на GitHub

CleanYourTV — независимый open-source проект. Не аффилирован с производителями ТВ, Google или Яндексом.
```

**Length**: ~3200 chars ✅

---

## 🚀 Publishing Steps

### 1. Prepare Assets
```bash
# Create asset directory structure
mkdir -p rustore_assets/{icon,feature_graphic,screenshots_tv,screenshots_phone,descriptions}
```

### 2. Build Release AAB
```bash
# Option A: GitHub Actions (recommended)
# Push tag v4.0.0 → Actions builds AAB → Download from Release

# Option B: Local (requires JDK 17 + Android SDK)
cd launcher
./gradlew bundleRustoreRelease
# Output: app/build/outputs/bundle/rustoreRelease/app-rustore-release.aab
```

### 3. Register on Rustore
1. Go to: https://developer.rustore.ru/
2. Register as developer (individual or company)
3. Verify identity (Gosuslugi for individuals)
4. Create new application → "Android TV" platform

### 4. Fill Listing
- Upload all assets
- Copy descriptions from above
- Set category: "Персонализация"
- Age rating: 3+
- Privacy policy URL: `https://github.com/Gathin23/cleanyourtv/blob/main/PRIVACY_POLICY_RU.html`

### 5. Submit for Review
- Review takes 1-3 business days
- Monitor developer console for feedback
- Once approved → Publish!

---

## 🔗 Useful Links

| Resource | URL |
|----------|-----|
| Rustore Developer Console | https://developer.rustore.ru/ |
| Rustore Guidelines | https://developer.rustore.ru/doc |
| Android Asset Studio | https://romannurik.github.io/AndroidAssetStudio/ |
| Figma (free design) | https://figma.com |
| OpenWeatherMap API | https://openweathermap.org/api |
| Яндекс Погода API | https://yandex.ru/dev/weather/ |
| Privacy Policy Template | This repo: `PRIVACY_POLICY_RU.html` |

---

## 📱 Testing Before Submit

Test on these device types if possible:
- [ ] Android TV 8-9 (Xiaomi Mi Box, Shield)
- [ ] Android TV 10-11 (Sony, Philips, TCL)
- [ ] Google TV 12-14 (Chromecast GTV, Xiaomi Stick 4K)
- [ ] China-market (Xiaomi HyperOS, TCL, Hisense)
- [ ] Projectors (XGIMI, Dangbei, Wanbo)

Automated tests:
```bash
./gradlew lintDebug testDebugUnitTest connectedAndroidTest
```

---

## 📦 Version Management

| Version | Code | Notes |
|---------|------|-------|
| 4.0.0 | 400 | First Rustore release |
| 4.0.1 | 401 | Bug fixes |
| 4.1.0 | 410 | New features |

Use semantic versioning: MAJOR.MINOR.PATCH
GitHub Actions auto-builds on `v*` tags.

---

*Guide created: 2026-12-12*
*Target: Rustore release v4.0.0 "Perun"*