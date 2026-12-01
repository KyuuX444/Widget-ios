# Photo Widget (iOS Photo Widget for Android)

Aplikasi Android native **Photo Widget** yang terinspirasi dari pengalaman dan estetika Photo Widget pada iOS 18 / iOS 26. Dirancang dengan prinsip minimalis, ringan, hemat RAM, dan 100% memproses serta menyimpan foto secara lokal tanpa koneksi server.

---

## 1. Fitur Utama

- **Desain Minimalis Bergaya iOS 18 / iOS 26**
  - Sistem warna *Grouped Inset Surface* (Light Mode `#F2F2F7` & Pure Dark Mode `#000000` / `#1C1C1E`).
  - Tipografi bersih (*Plus Jakarta Sans* & *Inter*), sudut membulat (*continuous rounded corners*), dan animasi transisi halus.
- **Photo Gallery & Multi-Album**
  - Pilih banyak foto sekaligus menggunakan **Android Photo Picker** (`PickMultipleVisualMedia`) maupun **Storage Access Framework** (`OpenMultipleDocuments`) tanpa meminta permission penyimpanan yang invasif.
  - Buat, ganti nama, dan hapus album foto.
  - Atur urutan foto (*reorder*) dan hapus foto kapan saja.
  - Semua foto disalin dan dioptimalkan ke penyimpanan internal aplikasi (`filesDir/widget_photos/`) sehingga URI tidak pernah kedaluwarsa.
- **Native Android App Widgets (3 Ukuran)**
  - **Small (2×2)** — `SmallPhotoWidgetProvider`
  - **Medium (4×2)** — `MediumPhotoWidgetProvider`
  - **Large (4×4)** — `LargePhotoWidgetProvider`
  - Tanpa margin yang mengganggu, memenuhi seluruh area widget, dan menyesuaikan rasio ukuran widget secara otomatis.
- **Mode Manual, Automatic & Both**
  - **Mode Manual**: Pilih foto spesifik dari galeri untuk ditampilkan secara statis; ganti kapan saja dengan satu ketukan.
  - **Mode Automatic**: Rotasi slideshow otomatis dengan pilihan interval **5 menit, 15 menit, 30 menit, 1 jam, 6 jam, 12 jam, atau 24 jam**, urutan **Berurutan (Sequential)** atau **Acak (Shuffle)**, serta tombol aktif/nonaktif slideshow.
- **Kustomisasi Widget Lengkap**
  - **Corner Radius** (`0dp` – `44dp`, termasuk preset iOS `24dp`).
  - **Fit / Fill** (*Edge-to-edge Center Crop* atau *Full-frame Fit*).
  - **Image Crop Focus** (*Center*, *Top / Face*, *Bottom*).
  - **Photo Transition** (*Crossfade*, *Gentle Scale*, *Slide*, *Instant*).
  - **Corner Next Button** opsional pada widget untuk mengganti foto langsung dari Home Screen.

---

## 2. Struktur Folder & Arsitektur Project

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/example/
│   ├── MainActivity.kt                  # Entry point Activity (Edge-to-Edge + Compose)
│   ├── data/
│   │   ├── Models.kt                    # Domain models & enums (Mode, Interval, Size, Settings)
│   │   ├── PhotoEntities.kt             # Room entities (AlbumEntity, PhotoEntity)
│   │   ├── PhotoDao.kt                  # Room DAO (reactive Flow queries & ordering)
│   │   ├── PhotoDatabase.kt             # Room Database singleton
│   │   ├── BitmapOptimizer.kt           # Downsampled decoding, LRU cache, rounded crop renderer
│   │   ├── PreferencesManager.kt        # Jetpack DataStore Preferences manager
│   │   └── PhotoRepository.kt           # Local photo storage, album CRUD, slideshow resolution
│   ├── widget/
│   │   ├── PhotoWidgetProviders.kt      # Small (2x2), Medium (4x2), Large (4x4) AppWidgetProviders & BootCompletedReceiver
│   │   ├── WidgetUpdater.kt             # RemoteViews renderer & AppWidgetManager pin/sync helper
│   │   └── SlideshowScheduler.kt        # WorkManager background scheduler (5m..24h intervals)
│   └── ui/
│       ├── PhotoWidgetViewModel.kt      # MVVM state holder
│       ├── HomeScreen.kt                # Main iOS-style screen (Adaptive Compact & Expanded layout)
│       ├── components/
│       │   ├── IosComponents.kt         # Reusable iOS grouped sections, switches, segmented controls
│       │   ├── PhotoPicker.kt           # Android Photo Picker & SAF multi-image controller
│       │   ├── WidgetPreviewSection.kt  # Live interactive 2x2 / 4x2 / 4x4 widget preview
│       │   ├── AlbumGallerySection.kt   # Album management & reorderable photo grid
│       │   └── CustomizationSection.kt  # Mode, interval, corner radius, fit/fill, crop & theme
│       └── theme/
│           ├── Color.kt
│           ├── Type.kt
│           └── Theme.kt
└── res/
    ├── drawable/                        # Widget backgrounds, icons & starter sample photos
    ├── font/                            # Bundled Inter & Plus Jakarta Sans fonts
    ├── layout/
    │   └── widget_photo.xml             # Edge-to-edge RemoteViews widget layout
    ├── values/
    │   ├── colors.xml
    │   ├── strings.xml
    │   └── themes.xml
    └── xml/
        ├── widget_info_small.xml        # 2x2 AppWidget metadata
        ├── widget_info_medium.xml       # 4x2 AppWidget metadata
        └── widget_info_large.xml        # 4x4 AppWidget metadata
```

---

## 3. Instruksi Build (Android Studio & CLI)

### Prasyarat
- **Android Studio** Ladybug / Meerkat atau lebih baru.
- **JDK 11+** (disarankan JDK 17).
- **Android SDK** dengan `compileSdk 36` dan `minSdk 26` (Android 8.0+).

### Langkah Build di Android Studio
1. Buka **Android Studio** → pilih **Open** dan arahkan ke root folder project ini.
2. Tunggu proses **Gradle Sync** selesai.
3. Pilih perangkat fisik atau Emulator Android (API 26+), lalu klik **Run 'app'** (`Shift + F10`).

### Langkah Build APK Debug melalui Terminal
Jalankan perintah berikut dari root directory project:

```bash
gradle :app:assembleDebug
```

File APK debug akan dihasilkan di:
`app/build/outputs/apk/debug/app-debug.apk`

### Menjalankan Unit & Robolectric Tests
```bash
gradle :app:testDebugUnitTest
```
