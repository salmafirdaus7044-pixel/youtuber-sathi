# Security Architecture — YouTuber Sathi

## Core Principles

1. **Zero Secrets in Client or Repo:**
   - Never commit `.env`, `google-services.json`, `firebase-applet-config.json`, `*.jks`, `*.keystore`, OAuth client secrets, or service account keys.
   - All privileged API keys (YouTube, Places, Gemini) live exclusively on the Cloud Run backend.
2. **Server-Side Token Verification:**
   - Backend validates Firebase ID Tokens with revocation checking (`verifyIdToken(token, true)`) and fetches the active member's role from Firestore.
3. **Least-Privilege RBAC:**
   - Super Admin powers (`manage_team_roles`, `manage_invites`, `manage_app_settings`, `connect_youtube_oauth`, `view_private_youtube_analytics`) are locked strictly to `role == "owner"`.
   - Clients can never self-assign or escalate `role`.
4. **OAuth 2.0 Security:**
   - YouTube Analytics OAuth 2.0 runs via backend Authorization Code flow. Refresh tokens are encrypted at rest and never sent to the Android app.
5. **Android Hardening:**
   - `android:allowBackup="false"` prevents unauthorized backup extraction.
   - Release builds enable R8 minification & resource shrinking.
   - Runtime location/notification permissions are requested strictly on demand.
   - Release signing uses GitHub Actions Secrets (`ANDROID_KEYSTORE_BASE64`, passwords, alias).
6. **Firestore Rules Governance (Phase 4 & 9):**
   - Rules are authored via the dedicated security rules workflow, independently audited to score >= 4/5 before deployment, and verified against unauthorized reads/writes.
