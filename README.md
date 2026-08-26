# SecureDiary

> **A privacy-first, fully offline Android diary application protected by hardware-backed encryption at rest.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-purple.svg?style=flat-square&logo=kotlin)](https://kotlinlang.org)
[![Android](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-green.svg?style=flat-square&logo=android)](https://developer.android.com)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20Material%203-4285F4.svg?style=flat-square&logo=jetpackcompose)](https://developer.android.com/jetpack/compose)
[![SQLCipher](https://img.shields.io/badge/Encryption-SQLCipher%20256--bit%20AES-orange.svg?style=flat-square&logo=sqlite)](https://www.zetetic.net/sqlcipher/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg?style=flat-square)](LICENSE)

---

## 📖 Overview

**SecureDiary** is a native Android diary application architected around a strict zero-trust, privacy-by-design philosophy. Unlike conventional cloud-synchronized note apps, all diary entries and user data reside exclusively on the physical device, locked behind 256-bit AES database encryption at rest.

The app completely omits the Android `INTERNET` permission, guaranteeing that thoughts, personal reflections, and metadata remain 100% private, sovereign, and air-gapped from third-party servers.

---

## ✨ Features

- 📅 **Month-Grid Interactive Calendar**: Seamless navigation with day-of-week headers, previous/next month browsing, "Jump to Today" shortcut, and daily summary previews.
- 🎨 **Mood Tracking**: Log your emotional journey with 8 distinct mood chips (`Happy`, `Sad`, `Neutral`, `Anxious`, `Excited`, `Angry`, `Grateful`, `Tired`) that render colored indicator dots on calendar dates.
- 🔒 **Biometric & PIN Authentication**: Unlock instantly with fingerprint/face authentication or a 4-digit Master PIN via custom animated keypad dots.
- ⏱️ **Debounced Auto-Save**: Silent 1.2-second background auto-save with a live timestamp badge (`Saved at HH:mm:ss`) ensures zero lost thoughts without spamming database writes.
- 🔍 **Real-Time Full-Text Search**: Instant search across titles, diary entries, and dates with keyword highlight excerpts in results.
- 📋 **Option B Sensitive Clipboard**: Proactively clears copied diary entries after 60 seconds with `EXTRA_IS_SENSITIVE` tags to prevent system clipboard leaks.
- 🌓 **Dynamic Material 3 Theming**: Sleek AMOLED dark theme, crisp light theme, and system auto-switch support.
- 🛡️ **Screen & Task Switcher Protection**: Enforced `FLAG_SECURE` blocks screenshots, screen recording, and OS task snapshots.

---

## 🔐 Security Architecture

Security is the core foundation of SecureDiary, implemented across multiple defense-in-depth layers:

```
┌─────────────────────────────────────────────────────────────┐
│                    Application UI Layer                     │
│   • FLAG_SECURE (Anti-Screenshot / Task Snapshot Guard)     │
│   • 60-Second Sensitive Clipboard Auto-Purge                │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                  Authentication Subsystem                   │
│   • PBKDF2WithHmacSHA256 (210,000 Iterations, 16B Salt)     │
│   • BiometricPrompt (Strong Biometrics + CryptoObject)      │
│   • Progressive Lockout Backoff (30s, 60s, 120s, 300s)      │
│   • Background Auto-Lock on App Switch / Screen Off         │
└──────────────────────────────┬──────────────────────────────┘
                               │
┌──────────────────────────────▼──────────────────────────────┐
│                    Storage & Cryptography                   │
│   • Android Keystore MasterKey (AES256-GCM)                 │
│   • EncryptedSharedPreferences (Database Passphrase Wrap)   │
│   • SQLCipher 256-bit AES-CBC / AES-GCM Encrypted Room DB   │
│   • Air-Gapped (Zero Network Permissions in Manifest)       │
└─────────────────────────────────────────────────────────────┘
```

1. **SQLCipher 256-bit Full Database Encryption**:
   - The SQLite database is fully encrypted at rest using `net.zetetic:android-database-sqlcipher:4.5.4` on top of Room via `SupportFactory`.
   - Raw database files pulled from device storage are indistinguishable from random bytes.
2. **Hardware Keystore-Backed Passphrase Wrapping**:
   - The SQLCipher database passphrase is a cryptographically strong 256-bit random key generated via `SecureRandom`.
   - The passphrase is never hardcoded, never derived from the PIN, and stored in `EncryptedSharedPreferences` backed by the Android Hardware Keystore (AES256-GCM).
3. **OWASP-Compliant PBKDF2 PIN Derivation**:
   - User PINs are hashed using `PBKDF2WithHmacSHA256` with a named constant of **210,000 iterations** and a unique 16-byte random salt.
   - Verification uses `MessageDigest.isEqual` for constant-time comparison against timing attacks.
   - Cryptographic computation runs asynchronously off the Main UI thread on `Dispatchers.Default` for instant keypad responsiveness.
4. **Brute-Force Resistance & Lockout Backoff**:
   - 5 consecutive incorrect PIN attempts trigger an escalating lockout timer (30s, 60s, 120s, 300s), disabling input until elapsed.
5. **Zero Network Permissions**:
   - `AndroidManifest.xml` explicitly declares zero network permissions (`android.permission.INTERNET` is omitted). No analytics, telemetry, or third-party SDKs exist.
6. **No-Sensitive-Logging Policy**:
   - Zero occurrences of `Log.*` exist in the codebase. Diary content, queries, PINs, and cryptographic keys are strictly banned from system logs.

---

## 🛠️ Tech Stack

| Component | Technology | Description |
|---|---|---|
| **Language** | Kotlin 2.0.21 | 100% Kotlin codebase with Coroutines & StateFlow |
| **UI** | Jetpack Compose + Material 3 | Modern declarative UI, dynamic colors & theme engine |
| **Architecture** | MVVM + Repository Pattern | Clean separation of concerns with reactive data flows |
| **Dependency Injection** | Dagger Hilt 2.51.1 | Scoped dependency injection for ViewModels and Repositories |
| **Local Database** | Room 2.6.1 + SQLCipher 4.5.4 | SQLite ORM running on top of 256-bit encrypted cipher driver |
| **Authentication** | AndroidX Biometric 1.2.0-alpha05 | `BiometricPrompt` with biometric hardware capability verification |
| **Crypto & Storage** | AndroidX Security Crypto 1.1.0-alpha06 | Keystore MasterKey and `EncryptedSharedPreferences` |
| **Testing** | JUnit4, MockK, Turbine, Compose UI Test | Unit testing and instrumented Compose UI test suite |

---

## 📸 Screenshots

<!-- Note: Add device screenshots into docs/screenshots/ directory -->

| Lock Screen | Calendar Screen | Entry Editor | Search & Settings |
|:---:|:---:|:---:|:---:|
| ![Lock Screen](docs/screenshots/lock-screen.png) | ![Calendar Screen](docs/screenshots/calendar-screen.png) | ![Entry Editor](docs/screenshots/entry-editor.png) | ![Settings Screen](docs/screenshots/settings-screen.png) |

---

## 📁 Project Structure

```
com.example.securediary/
├── data/
│   ├── local/
│   │   ├── dao/                 # Room DAOs (EntryDao with unique date constraints)
│   │   ├── entity/              # Room Entities (EntryEntity, Mood enum, TypeConverters)
│   │   └── SecureDiaryDatabase  # Encrypted Room DB with SQLCipher SupportFactory
│   ├── repository/              # Repository interfaces & implementations (Auth, Entry)
│   └── security/                # CryptoManager, PinHasher, BiometricAuthHelper, ClipboardHelper
├── di/                          # Hilt Modules (DatabaseModule, RepositoryModule, CoroutinesModule)
├── navigation/                  # Navigation routes & Compose NavHost graph
├── ui/
│   ├── calendar/                # Month calendar grid, day previews & CalendarViewModel
│   ├── entry/                   # Debounced auto-save diary editor & EntryViewModel
│   ├── search/                  # Full-text real-time search with highlights & SearchViewModel
│   ├── security/                # Master PIN setup, LockScreen, NumericKeypad & SecurityViewModel
│   ├── settings/                # Security settings, PIN change dialog & SettingsViewModel
│   └── theme/                   # Material 3 Color palette, Typography, Shapes & Theme engine
├── MainActivity.kt              # FLAG_SECURE enforcement & lifecycle auto-lock observer
└── SecureDiaryApp.kt            # Hilt Application container & SQLCipher library loader
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio**: Ladybug / Meerkat (or newer)
- **Android SDK**: `minSdk = 26` (Android 8.0 Oreo), `targetSdk = 35` (Android 15)
- **JDK**: Java 17

### Installation & Build
1. Clone the repository:
   ```bash
   git clone https://github.com/gokullaxman/securediary.git
   cd securediary
   ```
2. Open the project in Android Studio.
3. Build the debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
4. Install directly to a connected device or emulator:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

---

## 🧪 Testing

SecureDiary includes a comprehensive test suite across unit tests and instrumented Compose UI tests.

### Run Unit Tests
Executes all 38 unit tests covering `PinHasher`, `AuthRepository` lockout escalation, `EntryRepository` date deduplication, and ViewModels (`CalendarViewModel`, `EntryViewModel`, `SearchViewModel`, `SettingsViewModel`, `SecurityViewModel`):
```bash
./gradlew testDebugUnitTest
```

### Run Instrumented UI Tests
Executes end-to-end Compose UI test scenarios on a connected device or emulator:
```bash
./gradlew connectedAndroidTest
```

---

## 📄 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
