# Architecture Specification — AI Outfit Planner

This document details the software architecture, combinatorial wardrobe styling algorithms, weather context ingestion, and local-first data model powering the **AI Outfit Planner** Android application.

---

## 1. Architectural Philosophy

The application is engineered around three core principles:

1. **Deterministic Rule Engine with AI Augmentation:** Outfit assembly relies on an algorithmic baseline (`WardrobeIntelligenceEngine`) that evaluates clothing categories, color harmonies, and weather parameters deterministically on-device. Multimodal generative AI (Google Gemini) provides optional high-level styling commentary and garment auto-tagging.
2. **Context-Aware Recommendations:** Outfits are synthesized dynamically based on real-world constraints: current local ambient temperature, precipitation, calendar occasion dress codes (Casual, Work, Formal, Athletic), and laundry availability.
3. **Local-First Wardrobe Sovereignty:** Photographs of your personal wardrobe, wear frequency logs, cost-per-wear analytics, and style preferences remain strictly on your physical device inside an encrypted SQLite/Room database.

---

## 2. Layered System Architecture

```mermaid
flowchart TD
    subgraph Presentation["Presentation Layer (Jetpack Compose + Material 3)"]
        HOME[HomeScreen\nDaily Weather Widget & Hero Outfit Card]
        WARDROBE[WardrobeScreen\nCategorized Clothing Grid & Laundry Status]
        CREATE[CreateOutfitScreen\nInteractive Layered Slot Canvas & AI Generator]
        HISTORY[HistoryScreen\nWear Log Calendar & Cost-Per-Wear Stats]
        PROFILE[MeScreen\nStyle Profile, Formality & Color Preferences]
        VM[MainViewModel\nStateFlows & Coroutines]
    end

    subgraph IntelligenceEngine["Wardrobe Intelligence & Rule Engine"]
        WIE[WardrobeIntelligenceEngine\nCombinatorial Pairing, Color Harmony & Weather Rules]
        COLOR[ColorHarmonyRules\nNeutral Pairings & Complementary Palettes]
        WEATHER[WeatherContextEngine\nTemperature Bands & Rain/Snow Envelopes]
    end

    subgraph AIAugmentation["AI Vision & Generative Stylist"]
        GEMINI[GeminiAIService\nMultimodal Clothing Auto-Tagger & Stylist Review]
    end

    subgraph Persistence["Local-First Data & Image Storage"]
        ROOM[(Room Database\nwardrobe_database.db)]
        IMGSTORE[ImageStorageHelper\nSandboxed Internal Storage: /data/data/...]
        SEC[LockScreen / KeyStore\nPIN Security & Session Lock]
    end

    HOME --> VM
    WARDROBE --> VM
    CREATE --> VM
    HISTORY --> VM
    PROFILE --> VM
    VM --> WIE
    WIE --> COLOR
    WIE --> WEATHER
    VM --> GEMINI
    VM --> ROOM
    VM --> IMGSTORE
    SEC --> VM
```

---

## 3. Combinatorial Styling Pipeline (`WardrobeIntelligenceEngine`)

The recommendation engine executes an on-device 5-stage pipeline to assemble complete outfits from available items:

```mermaid
flowchart TD
    ALL[All Wardrobe Items] --> F_LAUNDRY[Filter 1: Laundry Availability\nExclude items marked 'in laundry']
    F_LAUNDRY --> F_WEATHER[Filter 2: Weather Appropriateness\nMatch Temperature Band & Precipitation]
    F_WEATHER --> F_OCCASION[Filter 3: Occasion & Formality\nCasual, Business, Formal, Active]
    F_OCCASION --> PAIRING[Stage 4: Structural Category Slotting\nTop + Bottom + Shoes + Optional Outerwear]
    PAIRING --> HARMONY[Stage 5: Color Harmony Scoring\nEvaluate Neutral Balances & Complementary Hues]
    HARMONY --> RANK[Ranked Outfits List\nTop Recommendation Assigned to Daily Hero Card]
```

### 3.1 Structural Category Pairing Rules
* **Mandatory Slots:** Every standard outfit requires at least one **Top**, one **Bottom**, and one pair of **Shoes**.
* **Layering Rules:** Outerwear (Jackets, Coats, Blazers) can layer over Tops/Bottoms.
* **Mutual Exclusivity:** A single outfit cannot contain conflicting items in the same fundamental slot (e.g., two pairs of pants).

### 3.2 Color Harmony Matrix
* **Universal Neutrals:** `Black`, `White`, `Navy`, `Grey`, `Charcoal`, `Beige`, `Cream`, `Khaki`, `Brown`, `Tan`, `Silver`.
  $$\text{If } \text{Color}_A \in \text{Neutrals} \lor \text{Color}_B \in \text{Neutrals} \implies \text{Compatible}$$
* **Curated Complementary & Analogous Harmonies:**
  * Blue + Brown / Tan
  * Olive + Beige / Cream
  * Burgundy + Navy
  * Forest Green + Earth Brown

### 3.3 Environmental Weather Bands
* **Cold ($T < 15^\circ\text{C}$):** Requires heavier fabrics; mandates an Outerwear layering slot (Coat, Jacket, Sweater).
* **Moderate ($15^\circ\text{C} \le T \le 24^\circ\text{C}$):** Versatile layering; light sweaters, shirts, jeans, chinos.
* **Hot ($T > 24^\circ\text{C}$):** Breathable, lightweight fabrics (linen, cotton, shorts, tees); prohibits heavy wool outerwear.
* **Rain Condition:** Flags water-resistant footwear and outer protective layers.

---

## 4. Multimodal Vision & Generative AI (`GeminiAIService`)

### 4.1 Clothing Photo Auto-Tagging
When a user photographs a new clothing item, the image is compressed and sent to Gemini:
* Extracts garment category (`Tops`, `Bottoms`, `Shoes`, `Outerwear`, `Accessories`).
* Identifies dominant colors and accent hues.
* Detects pattern style (Solid, Striped, Plaid, Floral, Graphic).
* Determines seasonality (Spring, Summer, Fall, Winter, All-Season).
* Estimates formality level (1 = Ultra-Casual to 5 = Black Tie).

### 4.2 Generative Stylist Commentary
If a `GEMINI_API_KEY` is present, Gemini evaluates the assembled combination and generates brief, conversational styling tips (e.g., *"Rolling your chinos and wearing no-show socks with these white sneakers elevates this casual linen look"*).

---

## 5. Database Schema (`AppDatabase`)

```mermaid
erDiagram
    clothing_items ||--o{ outfit_items : "included_in"
    outfits ||--o{ outfit_items : "comprises"
    outfits ||--o{ wear_logs : "worn_on"
    users ||--o{ clothing_items : "owns"
    users ||--o{ outfits : "saves"
    users ||--o{ style_profiles : "configures"

    clothing_items {
        string id PK
        string userId FK
        string name
        string category
        string subCategory
        string colorsJson
        string seasonsJson
        string occasionsJson
        string localImageUri
        boolean inLaundry
        float purchasePrice
        long createdAt
    }

    outfits {
        string id PK
        string userId FK
        string name
        string occasion
        float weatherTempC
        string stylistNotes
        long createdAt
    }

    outfit_items {
        string id PK
        string outfitId FK
        string clothingItemId FK
        string slotType
    }

    wear_logs {
        string id PK
        string outfitId FK
        string date
        string occasion
        long loggedEpoch
    }

    style_profiles {
        string userId PK
        string preferredFormality
        string favoriteColorsJson
        string fitPreference
    }
```

---

## 6. Storage & Security Architecture

* **Local Sandboxed Photos:** Captured clothing images are saved directly to internal app storage (`context.filesDir/wardrobe_images/`) and managed via `ImageStorageHelper`. No photos are uploaded to any public CDN.
* **Cost-Per-Wear Analytics:**
  $$\text{CostPerWear} = \frac{\text{PurchasePrice}}{\max(1, \text{TimesWorn})}$$
* **PIN Lock Protection:** Optional PIN guard protecting wardrobe photos and wear history from local inspection.
