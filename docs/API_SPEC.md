# Backend API Specification

Base URL: Deployed Google Cloud Run service (configured via `API_BASE_URL` in Android `config.properties` — never hardcoded secrets).  
Authentication: All `/api/v1/*` endpoints (except `/health` and `/api/v1/status`) require `Authorization: Bearer <FIREBASE_ID_TOKEN>`.

## Phase 2 Endpoints (Implemented & Tested)

| Method & Path | Auth | Description |
| :--- | :--- | :--- |
| `GET /health` | Public | Service health, brand identity, capability flags (no secrets exposed) |
| `GET /api/v1/status` | Public | Honest integration readiness per phase |

## Planned Endpoints (Phases 5–8)

### Phase 5 — Food Trend Intelligence & Nearby Discovery
- `GET /api/v1/trends/food?region=IN&q=...` — Returns verified food-only trends with `sourceUrl`, `publishedAt`, `evidenceType`. Returns `data_unavailable` when live sources cannot be reached.
- `GET /api/v1/places/search?lat=...&lng=...&radius=...` or `?query=...` — Google Places API lookup for cafes/restaurants with real rating, review count, price level, address, website, map link, and `fetchedAt`.
- `POST /api/v1/places/:placeId/video-ideas` — Evidence-backed video concept ideas grounded in returned place details.

### Phase 6 — YouTube Channel Intelligence
- `GET /api/v1/youtube/public/channel` — Public channel info & latest videos via **YouTube Data API v3** (`metricScope: PUBLIC_DATA_API`).
- `POST /api/v1/youtube/oauth/start` — **Owner only.** Starts OAuth 2.0 Authorization Code flow for **YouTube Analytics API**.
- `GET /api/v1/youtube/oauth/callback` — Exchanges authorization code server-side; stores encrypted refresh token outside Firestore client access.
- `GET /api/v1/youtube/analytics/summary` — **Owner only.** Returns impressions, CTR, audience retention, watch time, subscriber delta (`metricScope: PRIVATE_OWNER_ANALYTICS`).

### Phase 7 — AI Video Review Assistant
- `POST /api/v1/ai/review-video` — Analyzes supplied/fetched real metrics and metadata only; explicitly states what cannot be evaluated (e.g., unprovided video footage).

### Phase 8 — Admin & Notifications
- `POST /api/v1/admin/invites` — **Owner only.** Creates email allowlist invite and records audit log.
- `PATCH /api/v1/admin/members/:uid/role` — **Owner only.** Updates team member role (prevents removing the last owner).
- `POST /api/v1/notifications/dispatch` — **Owner / Admin.** Sends FCM push notifications for announcements, tasks, or polls.
