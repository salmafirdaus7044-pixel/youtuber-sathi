# YouTuber Sathi — *The Umami Ledger*

Private AI-powered Food Blogging Team Management and Content Intelligence Android application built for **The Umami Ledger** (`https://youtube.com/@theumamiledger`).

> **Phase Status:** Phase 2 (Architecture, Database Design & Project Foundation) — verified locally; awaiting GitHub repository access to push.

## Brand Identity

- **App Name:** YouTuber Sathi
- **Primary Brand:** The Umami Ledger
- **Original Assets:** Stored untouched in `android/app/src/main/res/drawable-nodpi/umami_logo.png` and `umami_banner.png` (never AI-replaced or altered).

## Architecture Summary

| Layer | Technology |
| :--- | :--- |
| **Android App** | Kotlin, Jetpack Compose, Material 3, Coroutines/Flow (`compileSdk 35`, `minSdk 26`) |
| **Authentication** | Firebase Authentication (Google Sign-In) with Owner + Role-Based Access Control |
| **Database** | Cloud Firestore Enterprise (`youtuber-sathi-db`, region `asia-southeast1`) |
| **Notifications** | Firebase Cloud Messaging (Phase 8) |
| **Backend Proxy** | Node.js 22 + TypeScript + Express 5 on Google Cloud Run |
| **External APIs** | YouTube Data API v3, YouTube Analytics API (OAuth 2.0), Google Places/Maps, Gemini AI |
| **CI/CD** | GitHub Actions (automated unit tests, lint, signed release APK, GitHub Releases) |

## Repository Structure

```text
youtuber-sathi/
├── .github/workflows/       # CI checks & automated signed release APK pipeline
├── android/                 # Native Kotlin + Jetpack Compose Android app
├── backend/                 # Secure Cloud Run Node.js 22 / TypeScript API proxy
├── docs/                    # Architecture, DB schema, API spec, security & roadmap docs
├── firebase-blueprint.json  # Firestore Enterprise collection & entity schema
└── .firebaserc              # Firebase project mapping (no secrets)
```

## Security Guarantees

- **Zero secrets in APK or Git:** API keys, OAuth client secrets, refresh tokens, and signing keystores are never committed or shipped inside the Android app.
- **Strict RBAC:** Only the designated **Owner / Super Admin** can manage roles, invites, YouTube OAuth, private Analytics, and app settings.
- **Evidence-first data:** Missing live feeds, unavailable private analytics, or unconfigured APIs return explicit `Data unavailable` states — never fabricated numbers.

## Documentation

- [Architecture Guide](docs/ARCHITECTURE.md)
- [Database Schema & Access Matrix](docs/DATABASE_SCHEMA.md)
- [Backend API Specification](docs/API_SPEC.md)
- [Security Architecture](docs/SECURITY.md)
- [Implementation Roadmap](docs/ROADMAP.md)
- [Mobile APK Install Guide (বাংলা + English)](docs/MOBILE_INSTALL_GUIDE.md)

## Local Verification Commands

### Backend
```bash
cd backend
npm ci
npm run typecheck
npm run build
npm test
```

### Android
```bash
cd android
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
