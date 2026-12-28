# Database Schema — Cloud Firestore Enterprise

Database ID: `youtuber-sathi-db` (Location: `asia-southeast1`, Edition: Enterprise, Realtime Updates enabled).  
Canonical machine-readable blueprint: [`../firebase-blueprint.json`](../firebase-blueprint.json).

## Collections Overview

| Collection Path | Purpose | Who Can Read | Who Can Write |
| :--- | :--- | :--- | :--- |
| `/users/{uid}` | Team member profile, role, active flag, FCM tokens | Authenticated active team members (tokens private to self/owner) | Self updates profile/tokens only (never `role`/`active`); Owner manages roles |
| `/invites/{inviteId}` | Email allowlist before first sign-in | Owner (and invited user matching email) | Owner only |
| `/announcements/{announcementId}` | Broadcast team updates | Active team members | Owner / Admin |
| `/chat_messages/{messageId}` | Real-time team chat | Active team members | Active members create own; Owner / Admin moderate (soft delete) |
| `/polls/{pollId}` | Team polls | Active team members | Owner / Admin create/close; active members vote own key only |
| `/decisions/{decisionId}` | Finalized decisions log | Active team members | Owner / Admin |
| `/tasks/{taskId}` | Shared tasks, shooting & editing schedules | Active team members | Owner / Admin manage all; assignee updates status/notes on assigned task |
| `/content_ideas/{ideaId}` | Food blogging ideas with source link & timestamp | Active team members | Active members create; creator or Owner/Admin edits |
| `/saved_locations/{placeId}` | Bookmarked cafes/restaurants from real providers | Active team members | Active members save; Owner/Admin removes |
| `/notifications/{notificationId}` | Per-user notification inbox | Recipient user only | Server/Backend writes; recipient marks `read = true` |
| `/settings/{docId}` | Workspace & YouTube channel config | Active team members (non-secret fields only) | Owner only |
| `/audit_logs/{logId}` | Append-only privileged action log | Owner only | Backend/Admin SDK only (no client writes) |

## Indexing Plan (Phase 4 & 8)

- `chat_messages`: composite index on `(roomId ASC, createdAt DESC)`
- `tasks`: composite indexes on `(assigneeUid ASC, status ASC, dueAt ASC)` and `(category ASC, dueAt ASC)`
- `notifications`: composite index on `(recipientUid ASC, read ASC, createdAt DESC)`
- `announcements`: composite index on `(pinned DESC, createdAt DESC)`
