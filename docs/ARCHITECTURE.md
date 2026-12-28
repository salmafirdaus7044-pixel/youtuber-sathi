# Architecture — YouTuber Sathi

## 1. Platform Choice: Kotlin + Jetpack Compose vs. Flutter

**Decision:** Native **Kotlin + Jetpack Compose + Material 3**.

| Factor | Kotlin + Compose (Chosen) | Flutter |
| :--- | :--- | :--- |
| Target platforms | Android APK only (matches requirement) | Cross-platform overhead unused |
| Firebase / Maps / Location | First-party Android SDKs, zero plugin bridge | Requires community/wrapper bridges |
| Cloud CI/CD build | Faster, cleaner Gradle/SDK pipeline | Extra Dart/Flutter SDK download & maintenance |
| Long-term Android maintenance | Official Google recommended stack | Extra layer when Android APIs evolve |

## 2. High-Level System Architecture

```text
Android Client (Kotlin + Jetpack Compose)
  ├── Presentation (Screens, ViewModels, StateFlow)
  ├── Domain (RBAC Models, Use Cases, DataAvailability)
  ├── Data (Firebase Auth, Firestore, FCM, Backend Retrofit Client)
  └── Original Brand Assets (umami_logo.png, umami_banner.png)
          │
          │ HTTPS + Firebase ID Token (NO API secrets in APK)
          ▼
Cloud Run Backend Proxy (Node.js 22 + TypeScript + Express 5)
  ├── Auth Middleware (Firebase Admin ID token verification + Firestore RBAC lookup)
  ├── Food Trends Service (Phase 5: YouTube Data API v3 + curated food RSS)
  ├── Nearby Places Service (Phase 5: Google Places / Maps Platform)
  ├── YouTube Service (Phase 6: Data API v3 + OAuth 2.0 Analytics API)
  ├── AI Review Service (Phase 7: Gemini API grounded in real fetched data)
  └── Audit Logger (Privileged action trail)
          │
          ▼
Cloud Firestore Enterprise (youtuber-sathi-db, asia-southeast1)
```

## 3. Cloud Infrastructure (Free Starter Tier)

- **GCP / Firebase Project:** `responsive-correlate-84flp`
- **Tier:** Google Cloud Starter Tier (free sandbox; no billing attached)
- **Region:** `asia-southeast1`
- **Firestore Database:** `youtuber-sathi-db` (Enterprise Edition, Firestore Data Access + Realtime Updates enabled, `--free-tier-limited`)
- **Registered Android App:** `com.theumamiledger.youtubersathi` (`1:840784904335:android:9687bb9ab21a0dfde730fa`)

## 4. Role-Based Access Control (RBAC)

| Role | Super Admin Settings & Roles | YouTube OAuth & Private Analytics | Announcements / Polls / Moderation | Chat / Tasks / Public Stats / Discovery |
| :--- | :---: | :---: | :---: | :---: |
| `owner` | ✅ | ✅ | ✅ | ✅ |
| `admin` | ❌ | ❌ | ✅ | ✅ |
| `editor` | ❌ | ❌ | ❌ | ✅ |
| `videographer` | ❌ | ❌ | ❌ | ✅ |
| `researcher` | ❌ | ❌ | ❌ | ✅ |
| `member` | ❌ | ❌ | ❌ | ✅ |

RBAC is enforced in **three layers**:
1. **Android UI** hides privileged actions from non-authorized roles.
2. **Backend middleware** verifies Firebase ID tokens + active Firestore role before executing privileged routes.
3. **Firestore Security Rules** (authored & independently audited in Phase 4) block direct unauthorized reads/writes.

## 5. Honest Data-Availability Policy

Every external module surfaces an explicit state:
- `AVAILABLE` — verified live data with source link and timestamp.
- `UNAVAILABLE` — live source unavailable or not yet configured.
- `REQUIRES_OWNER_AUTH` — private owner-only YouTube Analytics requires OAuth 2.0 consent.
- `ERROR` — upstream failure with retry guidance.

No placeholder metrics, fake trends, fake restaurants, or synthetic analytics are ever shown.
