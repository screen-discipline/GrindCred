# GrindCred 🏃‍♂️⚡

**GrindCred** is a modern, production-ready Android application built entirely with **Kotlin, Jetpack Compose, and Clean Architecture**. It acts as a powerful step-based credit tracking system. GrindCred automatically synchronizes with Google's **Health Connect API** to transform your daily physical hustle into a digitized localized credit system which will (in the future) power an app-blocking ecosystem. 

---

## 📸 Key Features Built So Far

### 1. Robust Health Connect Integration
- **Direct Connect Tracking:** Fetches live step data directly from Health Connect (powered natively by connected trackers like Google Fit).
- **OEM Permission Fallback Pipeline:** Engineered an intelligent multifold security fallback handler. Since several OEM providers (like Samsung) heavily restrict default API permission dialogues, GrindCred forces automated fallback execution—directly tunneling you to external system setting sheets if original ActivityResult wrappers are natively suppressed.

### 2. Gamified Local Cache Engine (Single Source of Truth)
- **Jetpack DataStore Implementation:** Entirely wiped off traditional SQLite and replaced it natively with preference DataStores operating asynchronously via Kotlin Coroutines.
- **Data-Driven Economics:** 
  - Every 1,000 steps equals *10 Credits*.
  - Strict daily limits applied at exactly 6,000 Steps (effectively capping daily progression at *60 Credits*). 
  - One-time initial sign-up bonus of *60 Credits* instantly upon initialization.
- **Absolute Immutability:** Operates heavily utilizing "deltas", ensuring that if external Health Connect engines experience synchronization dropouts on local counts, GrindCred refuses to deduct points off your wallet. 
- **Automated Timers:** Intelligent app-launch time evaluation. Ensures `totalCredits` are permanently preserved while wiping out variables like `todaySteps` when a new midnight crosses. 

### 3. Beautiful Jetpack Compose User Interfaces
No XML! Constructed heavily using functional UI principles with custom localized **Material 3 / Slate UI design elements**:
- **Setup Screen:** Clean gradient instruction boards prompting automatic health installations and app provisioning guidelines.
- **Home Screen Dashboard:** Features a stunning "Neon Glowing" modular credit display reflecting exact balance states (Neon Green/Gold/Red based on balance tier health). Also features animated circular-completion rings tracking overall physical steps along with a "Smart Messaging Engine" that computes modulus arithmetic against the 1,000-Step block size (i.e. *"Walk 130 more steps to earn 10 more credits!"*).
- **Settings Screen:** Contains the newly integrated "Monitored Apps" panel (detailed below).

### 4. Advanced App Surveillance Configuration
Users can type in a simple plain-text name natively (e.g. *"Instagram"*, *"TikTok"*, *"Snapchat"*) to add into GrindCred's surveillance pipeline.
- Uses natively bound `QUERY_ALL_PACKAGES` platform permissions combined with Android `PackageManager`.
- Case-insensitively parses the entire background OS structure matching human input dynamically across real package signatures (i.e. `com.instagram.android`).
- Converts it natively back into human-friendly data dynamically via a Lazy Column display system.
- Completely caches monitored packages continuously using native Kotlin Flows into Jetpack DataStore.

### 5. High-Frequency Watchdog Overlay Service
The most recent architectural leap is the implementation of a functional background enforcement system:
- **UsageStats & Event-Driven Monitoring**: Real-time foreground application tracking using the Android `UsageStatsManager` and `UsageEvents` pipeline.
- **Robust Launcher Detection**: Integrated intelligent system-level identification of the default home launcher. This ensures precise "block-reset" triggers when the user exits a monitored app to the home screen.
- **High-Response Modular Overlay**:
  - **Fast-Polling Engine**: Operates a 600ms detection loop (optimized for low-latency blocking without severe battery drain).
  - **Jetpack Compose Overlays**: Utilizes `WindowManager` with `TYPE_APPLICATION_OVERLAY` to project a fully reactive Material 3 UI on top of blocked applications.
- **Atomic Credit-Burning Logic**: Securely integrated with the `LocalCacheManager` to atomically deduct credits for "Unlocking" (10 Credits) or "Dismissing" (5 Credits) monitored apps.
- **Smart Session Persistence**: Intelligent tracking of "unlocked" states that automatically reset upon returning to the Home screen or switching to unmonitored activities, ensuring the blocker remains a "hard-to-bypass" tool.

---

## 🛠 Tech Stack Overview
- **Language**: Kotlin 2.1.0
- **UI Framework**: Jetpack Compose (BOM 2024.12.01)
- **Architecture**: MVVM (Model-View-ViewModel), leveraging `StateFlow`, `viewModelScope`, and unidirectional data flows.
- **Android Constraints**: Minimum SDK 26 (Android 8), Compile SDK 36.
- **Core Persistence**: `androidx.datastore:datastore-preferences:1.1.2`
- **Core API**: `androidx.health.connect:connect-client:1.1.0`
- **Build System**: Kotlin Gradle DSL (AGP 8.9.1)

---

## 💡 What's Coming Next?
- **Detailed Insights Dashboard**: Visualizing spending patterns and step trends over weeks/months.
- **Biometric Security Gate**: Optional fingerprint/face unlock to secure the GrindCred settings and credit balance.
- **Gamified Achievements**: Unlocking special "Neon UI Themes" based on long-term physical consistency.

---

## 🏛 Clean Architecture Structure
To ensure modularity and ease of onboarding, the codebase recently underwent a major restructuring into decoupled Clean MVVM standards:

- **`ui/`**: 
  - `screens/` - Modular Compose screens (`HomeScreen`, `SettingsScreen`).
  - `components/` - Reusable Compose assets (`AddStepsDialog`, `WeeklyStepsChart`).
  - `navigation/` - Centralized routing logic (`AppNavigation`).
  - `theme/` - Global color, shape, and typography standards.
- **`service/`**:
  - `overlay/` - The core Compose-powered `WindowManager` UI block system (`OverlayService`).
  - `usage/` - `UsageStatsManager` background daemon (`WatchdogManager`).
- **`data/`**:
  - `local/` - Single source of truth containing Preferences DataStore (`LocalCacheManager`).
  - `repository/` - Merges remote streams with local states (`StepsRepository`).
  - `health/` - Remote interface connecting directly to Google's Health Connect API (`HealthConnectManager`).
- **`model/`**: Centralized domain data models ensuring strictly typed flows (`CachedState`, `SyncResult`, `DaySteps`).
- **`viewmodel/`**: Dedicated unidirectional state handlers connecting UI and Data layers.
- **`utils/`**:
  - `constants/` - Hardcoded constants mapped cleanly to `AppConstants`.
  - `extensions/` & `helpers/` - General tooling for time bridging and permissions.
