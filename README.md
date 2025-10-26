# AI Outfit Planner & Smart Wardrobe

> **A private, local-first digital closet organizer and context-aware outfit stylist for Android.**  
> Digitize your clothes, receive weather-aware outfit recommendations, track your wear history, and maximize your wardrobe—completely offline with zero subscription fees and zero cloud tracking.

[![Platform](https://img.shields.io/badge/Platform-Android_7.0+_(API_24+)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Jetpack_Compose_Material_3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Database](https://img.shields.io/badge/Database-Room_SQLite_(Local)-003B57?logo=sqlite&logoColor=white)](https://developer.android.com/training/data-storage/room)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

## Why AI Outfit Planner?

Most people wear only 20% of their wardrobe 80% of the time, often standing in front of a full closet thinking:

> **"I have a closet full of clothes, but nothing to wear."**

**AI Outfit Planner** solves decision fatigue and revives underutilized clothing:
* **Context-Driven Styling:** Assembles outfits based on today's real-world weather and your calendar occasion.
* **Algorithmic Color Harmony:** Built-in rule engine matches neutral palettes and complementary color harmonies on-device.
* **Cost-Per-Wear Analytics:** Tracks how often each garment is worn to reveal which purchases were actually worth your money.
* **100% Wardrobe Sovereignty:** All photos and clothing logs stay strictly inside your phone's local storage.

---

## Features at a Glance

### Weather-Aware Daily Hero Outfit
* Wakes up to your local temperature and weather conditions (Rain, Sun, Cold, Wind).
* Automatically filters out weather-inappropriate items (e.g. no heavy wool coats on a $28^\circ\text{C}$ summer day; flags rain jackets and boots when raining).
* Surfaces a daily **Hero Outfit Card** ready to wear in seconds.

### Visual Digital Wardrobe
* Categorize items across **Tops**, **Bottoms**, **Shoes**, **Outerwear**, and **Accessories**.
* Filter by Season (**Spring**, **Summer**, **Fall**, **Winter**), Color, and Occasion (**Casual**, **Work**, **Formal**, **Active**).
* **Laundry Basket Toggle:** Flag items currently in the laundry so the recommendation engine won't suggest dirty clothes.

### Interactive Layered Outfit Canvas
* Visually mix and match tops, pants, jackets, shoes, and watches in dedicated layered slots.
* Test combinations with an on-screen preview before pulling clothes out of physical drawers.
* Save favorite custom outfits with personal notes.

### Combinatorial Intelligence Engine (100% Offline)
* **Structural Slot Rules:** Ensures every outfit contains a balanced Top, Bottom, and Shoes, with appropriate outerwear layering.
* **Color Harmony Matrix:** Automatically pairs universal neutrals (`Black`, `White`, `Navy`, `Grey`, `Khaki`, `Beige`, `Brown`) with complementary accents (`Burgundy + Navy`, `Olive + Beige`, `Blue + Tan`).
* Operates completely on-device on your local CPU without sending photos to any server.

### Gemini Multimodal AI Stylist (Optional)
* **Garment Auto-Tagging:** Snap a photo of a shirt or jacket, and Gemini automatically identifies category, fabric pattern, primary/accent colors, and formality level.
* **Stylist Commentary:** Generates conversational fashion tips for your selected outfit.

### Wear Log Calendar & Cost-Per-Wear
* Log outfits as you wear them.
* Automatic **Cost-Per-Wear (CPW)** calculator reveals the true value of your wardrobe over time:
  $$\text{Cost Per Wear} = \frac{\text{Purchase Price}}{\text{Times Worn}}$$

### Built-In Sample Capsule Wardrobe
* Comes with a built-in sample capsule wardrobe generator so you can test outfit recommendations immediately without having to photograph 30 items first.

---

## Directly Runnable Out of the Box?

> **YES! The app is 100% directly runnable out of the box.**

* **Includes Sample Clothes:** You can launch the app and immediately generate outfits using the built-in sample closet.
* **Offline Styling Engine:** All combinatorial pairing, color harmonies, and weather filters operate on-device via Kotlin code.
* **No Server Setup:** Operates entirely client-side using Android Room and sandboxed internal image storage.

---

## What Do You Need to Supply? (BYOK)

| Component | Status | Notes |
|---|---|---|
| **Wardrobe Catalog & Rule Engine** | **Included (Zero Setup)** | Runs on-device via Room SQLite. |
| **Color Harmony & Outfit Builder** | **Included (Zero Setup)** | Built-in deterministic styling engine. |
| **Sample Wardrobe Generator** | **Included (Zero Setup)** | Instant testing without taking photos. |
| **Google Gemini API Key** | **Optional** | For automated photo auto-tagging and AI stylist review. Grab a free key from [Google AI Studio](https://aistudio.google.com/). |
| **Weather API Key** | **Optional** | For live automated temperature fetching (manual temperature slider available). |
| **Google Drive Cloud Backup** | **Optional** | Direct REST v3 Google Drive cloud backup for encrypted wardrobe sync. |

---

## Quickstart: Running the App Locally

### Prerequisites
* [Android Studio](https://developer.android.com/studio) (Koala, Ladybug, or newer).
* Android SDK (API 24 or newer).
* JDK 17 or JDK 21 (bundled with Android Studio).

### Step 1: Clone the Repository
```bash
git clone https://github.com/HamrazAhmed/Outfit_Planner-AI.git
cd Outfit_Planner-AI
```

### Step 2: Configure Environment Variables (Optional)
If you want to enable Google Gemini AI styling:
1. Create a `.env` file in the project root:
   ```bash
   cp .env.example .env
   ```
2. Open `.env` and set your key:
   ```env
   GEMINI_API_KEY=AIzaSyYourActualKeyHere
   ```
*(If left blank, the offline combinatorial engine and outfit canvas work 100% out of the box!)*

### Step 3: Open in Android Studio & Run
1. Open Android Studio, click **Open**, and select this folder.
2. Wait for Gradle sync to complete.
3. Select an emulator or physical Android phone and press **Run** (`Shift + F10`).

### Step 4 (Alternative): Build APK from Terminal
```bash
# On Linux / macOS:
./gradlew assembleDebug

# On Windows (PowerShell):
.\gradlew.bat assembleDebug
```
The compiled debug APK will be generated at:  
`app/build/outputs/apk/debug/app-debug.apk`

---

## Architecture & Codebase

The project is structured according to **Clean Architecture**:

```
app/src/main/java/com/example/
├── MainActivity.kt               # Single Activity host with Edge-to-Edge display
├── ai/
│   ├── AIInterfaces.kt           # Styling and vision contract abstractions
│   ├── GeminiAIService.kt        # Multimodal Gemini API integration
│   └── WardrobeIntelligenceEngine.kt # Deterministic combinatorial pairing & color harmony
├── data/
│   ├── local/                    # Room Database, DAOs, Entities (Clothing, Outfits, Logs)
│   └── repository/               # WardrobeRepository (single source of truth)
├── model/
│   └── Models.kt                 # ClothingItem, Outfit, WeatherInfo, StyleProfile
├── ui/
│   ├── components/               # ClothingCard, OutfitHeroCard, category chips
│   ├── screens/                  # HomeScreen, WardrobeScreen, CreateOutfitScreen,
│   │                             # HistoryScreen, MeScreen, LockScreen
│   └── theme/                    # Material 3 colors, typography, dynamic themes
├── util/
│   ├── ImageStorageHelper.kt     # Internal sandboxed image storage
│   └── SampleWardrobeGenerator.kt# Instant capsule wardrobe generator for testing
└── viewmodel/
    └── MainViewModel.kt          # StateFlow & coroutine coordination
```

 For full system design, styling algorithms, and backup security flows, see **[SYSTEM_DESIGN.md](SYSTEM_DESIGN.md)**, **[ARCHITECTURE.md](ARCHITECTURE.md)**, and **[USER_MANUAL.md](USER_MANUAL.md)**.

---

## Security & Privacy Practices

* **Internal Image Sandbox:** Photos of your personal clothes are stored in `context.filesDir/wardrobe_images/` and never exposed to public galleries or cloud servers.
* **Zero Telemetry:** No analytics SDKs, no behavioral trackers, no advertising beacons.
* **Optional PIN Lock:** Protect your wardrobe catalog from local inspection.

---

## Contributing

Contributions, bug reports, and suggestions are welcome!
1. Fork the Project.
2. Create your Feature Branch (`git checkout -b feature/NewFeature`).
3. Commit your Changes (`git commit -m 'Add NewFeature'`).
4. Push to the Branch (`git push origin feature/NewFeature`).
5. Open a Pull Request.

---

## License

Distributed under the **MIT License**. See `LICENSE` for more information.
