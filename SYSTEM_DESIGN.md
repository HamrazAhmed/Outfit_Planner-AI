# System Design — AI Outfit Planner

**AI Outfit Planner** is an offline-capable digital wardrobe catalog and outfit recommendation Android app built with **Kotlin, Jetpack Compose, Room SQLite, Coil image loading, PBKDF2 + AES-256-GCM backup encryption, and optional Gemini multimodal integration**.

---

## 1. System Goals & Design Principles

1. **Deterministic Combinatorial Styling Core:** Outfit recommendations run on-device via `WardrobeIntelligenceEngine`, pairing garments by category slots, color harmony, formality clashes, weather bands, and laundry status without requiring cloud APIs.
2. **Optional Multimodal AI Augmentation:** `GeminiAIService` (via `AIInterfaces.kt`) optionally analyzes garment photos for category/color/pattern metadata and provides conversational styling commentary, with instant fallback to local rule output.
3. **Private Sandboxed Media:** Garment photos live strictly in internal app storage (`ImageStorageHelper`, `context.filesDir`) rather than public media galleries.
4. **End-to-End Encrypted Cloud Portability:** `WardrobeBackupManager` seals the entire wardrobe (`clothing_items`, `outfits`, `outfit_history`) into a passphrase-derived **AES-256-GCM** package synced via `GoogleDriveSyncManager`.

---

## 2. High-Level Component Architecture

```mermaid
flowchart TD
    subgraph UI["Presentation Layer (Jetpack Compose + Material 3)"]
        HOME["HomeScreen (Weather Context & Hero Outfit)"]
        WARD["WardrobeScreen (Catalog Grid & Laundry Filter)"]
        CREATE["CreateOutfitScreen (Slot Canvas & AI Generator)"]
        HIST["HistoryScreen (Wear Log & Cost-Per-Wear)"]
        ME["MeScreen (Style Profile, City, PIN, Drive Sync)"]
        LOCK["LockScreen (App Privacy Lock)"]
        VM["MainViewModel (AppUiState + StateFlows)"]
    end

    subgraph Intelligence["Styling & AI Layer"]
        WIE["WardrobeIntelligenceEngine (Compatibility, Color & Occasion Rules)"]
        GEM["GeminiAIService (Multimodal Tagging & Stylist Tips)"]
        SAMPLE["SampleWardrobeGenerator (Starter Capsule Closet)"]
    end

    subgraph Data["Persistence, Media & Encrypted Sync"]
        REPO["WardrobeRepository (+ DataStore Preferences)"]
        DB[("AppDatabase (Room SQLite, 3 Entities)")]
        IMG["ImageStorageHelper (Internal FilesDir Storage)"]
        BKP["WardrobeBackupManager (OPBK Container: 600k PBKDF2 + AES-256-GCM)"]
        DRV["GoogleDriveSyncManager (OkHttp REST v3)"]
    end

    UI --> VM --> WIE & GEM & REPO & BKP
    REPO --> DB & SAMPLE
    WARD --> IMG
    BKP --> DRV --> DriveAPI["Google Drive REST v3"]
```

---

## 3. Core Styling & Data Pipelines

### 3.1 Compatibility & Outfit Engine (`WardrobeIntelligenceEngine`)
- **Category Pairing Matrix (`areCategoriesPairable`):** Prevents duplicate primary slots (e.g., two `Tops` or two `Shoes` in one combination) while allowing `Outerwear` layering and universal `Accessories` pairing.
- **Color Harmony Matrix (`evaluateColorHarmony`):** Universal neutrals (`black`, `white`, `navy`, `grey`, `charcoal`, `beige`, `cream`, `khaki`, `brown`, `tan`, `silver`) match across items, alongside curated complementary pairs (`blue + brown`, `olive + beige`, `green + brown`, `burgundy + navy`, `blue + tan`).
- **Formality Guard (`areItemsCompatible`):** Rejects clashes such as combining `Sporty` items with strictly `Formal` pieces.
- **Impact Estimator (`countOutfitsForItem`):** Estimates how many new valid outfit combinations a candidate garment unlocks in the user's current closet.

### 3.2 Room Database Schema (`AppDatabase`, `Entities.kt`, `WardrobeDao.kt`)
- **`clothing_items` (`ClothingItemEntity`):** Stores garment attributes, JSON arrays (`colorsJson`, `seasonsJson`, `occasionsJson`), `wearCount`, `lastWorn`, `laundryStatus`, `purchasePrice`, and local `imagePath`/`thumbnailPath`.
- **`outfits` (`OutfitEntity`):** Stores generated/manual outfit assemblies (`itemIdsJson`), `style`, `occasion`, `weather`, `confidence`, `reservedEventName`, and `plannedDate`.
- **`outfit_history` (`OutfitHistoryEntity`):** Tracks worn outfits, ratings, dates, and feedback notes.

---

## 4. Security & Google Drive Cloud Backup (`WardrobeBackupManager`)

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant UI as MeScreen
    participant VM as MainViewModel
    participant BKP as WardrobeBackupManager
    participant DRV as GoogleDriveSyncManager

    User->>UI: Opens Drive Sync & enters Passphrase (+ Optional Token)
    UI->>VM: pushToGoogleDrive(passphrase, token)
    VM->>BKP: createEncryptedBackup(dao, passphrase)
    BKP->>BKP: Serialize clothing_items, outfits, outfit_history to JSON
    BKP->>BKP: Derive 256-bit key (PBKDF2WithHmacSHA256, 600k iters, 16B salt)
    BKP->>BKP: Encrypt with AES-256-GCM (12B IV) & prepend magic "OPBK" -> Base64
    BKP->>DRV: uploadToGoogleDrive(base64Payload, token)
    DRV->>DRV: Cache locally (filesDir/OutfitPlanner_Encrypted_Backup.pvault)
    alt OAuth Token Provided
        DRV->>DRV: Multipart POST or media PATCH to Google Drive REST v3
    end
    DRV-->>UI: Sync confirmation
```

- **Manifest Hardening:** `android:allowBackup="false"` prevents unauthorized ADB backup extraction of local photos and wardrobe metadata.
- **PIN Lock:** Configurable 4-digit privacy lock stored via DataStore (`WardrobeRepository`) and enforced in `LockScreen`.

---

## 5. Architectural Trade-Offs

- **Metadata Sync vs. Binary Photo Blobs:** `WardrobeBackupManager` serializes garment metadata, wear history, and internal image path references into JSON to keep Drive snapshots compact and fast, avoiding multi-hundred-megabyte image payloads over mobile networks.
- **Instant Onboarding (`SampleWardrobeGenerator`):** Seeds an initial capsule closet on first run so users can exercise outfit generation and cost-per-wear workflows before photographing their own wardrobe.
