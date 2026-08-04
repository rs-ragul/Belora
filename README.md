# Belora (CampusConnect)

Belora is an Android-based campus lost-and-found platform that helps students post, discover, and recover lost items.  
The project includes:

- **Android app** (`/home/runner/work/belora/belora/app`) built with Kotlin, XML + Jetpack Compose, Firebase Auth/Firestore/Functions/Messaging.
- **Firebase Cloud Functions** (`/home/runner/work/belora/belora/functions`) for backend logic.
- **Cloudflare Worker** (`/home/runner/work/belora/belora/cloudflare-worker`) for FCM worker integration.

---

## Features

- User registration and login (including Google auth support)
- Lost-item and found-item post flows
- Post detail views and user profiles
- Inbox/chat between users
- Chat request handling
- QR-based request and scan flow
- Resolve-and-rate flow after item handover
- FCM push notification handling
- Admin user utilities and cleanup helpers

---

## Tech Stack

### Android App
- Kotlin (JVM target 11)
- Android SDK: `minSdk 26`, `targetSdk 36`, `compileSdk 36`
- AndroidX + Material Components
- Jetpack Compose (UI modules present alongside XML activities)
- Firebase:
  - Authentication
  - Firestore
  - Cloud Functions
  - Cloud Messaging
- Google Play Services Auth
- Coroutines
- Ktor client + OkHttp
- Glide
- ZXing + JourneyApps barcode scanner

### Backend
- **Firebase Functions**
  - Node.js 20
  - `firebase-admin`
  - `firebase-functions`
- **Cloudflare Worker**
  - TypeScript worker entry at:
    `/home/runner/work/belora/belora/cloudflare-worker/src/index.ts`
  - Wrangler config:
    `/home/runner/work/belora/belora/cloudflare-worker/wrangler.toml`

---

## Repository Structure

```text
/home/runner/work/belora/belora
├── app/                        # Android application module
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/rs/campusconnect/
│       └── res/
├── functions/                  # Firebase Functions (Node.js)
│   ├── package.json
│   └── index.js
├── cloudflare-worker/          # Cloudflare Worker
│   ├── wrangler.toml
│   └── src/index.ts
├── gradle/
├── build.gradle
├── settings.gradle
└── firebase.json
