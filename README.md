# اقرأ (Iqra) — Modern Book Journal & Community App

Native Android application built with **Kotlin**, **Jetpack Compose**, **Google Firebase (Cloud Firestore + Auth)**, **Jetpack DataStore**, **Haze Liquid Glass**, and **Thmanyah (`خط ثمانية`)** Arabic typography.

> **Open-Source Security First**: Real Firebase credentials (`app/google-services.json`) are intentionally gitignored. Out of the box, the project auto-seeds a synthetic `google-services.json` from `app/google-services.json.example` so you can build and explore **Offline Demo Mode** immediately with zero setup, then swap in your own `google-services.json` when ready for live cloud sync.

---

## Features
- **Full Real-Time Cloud CRUD (Cloud Firestore)**: Add, browse, edit, and delete books (with confirmation dialogs), 1–10 ratings, favorites, reading shelves (`Want to Read`, `Reading`, `Completed`), community reviews with live likes, and favorite book quotes.
- **100 Curated Bilingual Starter Books**: 50 Arabic books + 50 English/world classics with verified family-friendly covers and synopses.
- **Dual Live Book Search**: 1-tap auto-fill via Google Books & Open Library APIs (no API keys required).
- **Email/Password + 1-Tap Guest Login**: Powered by Firebase Authentication (`signInAnonymously()` for instant guest demos), with a GPU-accelerated logo reveal on launch.
- **On-Device Preferences (Jetpack DataStore)**: Persists theme (`Crimson Midnight`, `Dark`, `Light`, `System`), bilingual `English / العربية` (with instant `LTR ↔ RTL` layout), default sort order, grid layout density, and annual reading goal strictly locally.
- **Privacy & Account Deletion**: Built-in permanent account deletion wiping Cloud Firestore user data, Firebase Auth credentials, and on-device Jetpack DataStore preferences.
- **Hardened Security**: Strict `firestore.rules`, HTTPS-only `network_security_config.xml`, URL/input perimeter validation, and an automated zero-leak scanner (`scripts/security-audit.sh`).

---

## Quick Start (Offline Demo Mode — Zero Setup)
1. Clone this repository:
   ```bash
   git clone https://github.com/1MEshh/iqra-books.git
   ```
2. Open the folder in **Android Studio** and click **Run**.
   - On first Gradle sync, `app/build.gradle.kts` automatically copies `app/google-services.json.example` to `app/google-services.json` (gitignored) so the app launches cleanly in **Offline Demo Mode**.

## Connecting Your Own Live Firebase Project (3 Minutes)
1. Create a project in [Firebase Console](https://console.firebase.google.com/) and add an Android app with package name **`com.iqra.books`**.
2. Download your **`google-services.json`** and replace `app/google-services.json` locally (never commit this file).
3. In **Authentication → Sign-in method**, enable **Email/Password** and **Anonymous**.
4. In **Firestore Database → Rules**, paste the contents of `firestore.rules` and click **Publish**.
5. Run `./scripts/security-audit.sh` before any commit to verify zero credentials are tracked.
