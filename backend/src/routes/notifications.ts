import { Router } from "express";
import { getMessaging } from "firebase-admin/messaging";
import type { Firestore } from "firebase-admin/firestore";
import { z } from "zod";
import {
  type PrincipalLookup,
  createAuthMiddleware,
  requirePermission,
} from "../middleware/auth.js";

const dispatchSchema = z.object({
  title: z.string().min(1).max(160),
  body: z.string().min(1).max(500),
  type: z.enum(["announcement", "chat", "task", "poll", "trend", "youtube"]),
  recipientUids: z.array(z.string().min(1).max(128)).min(1).max(100),
  deepLink: z.string().max(256).optional(),
});

export function createNotificationsRouter(opts: {
  db: Firestore;
  lookup: PrincipalLookup;
}): Router {
  const router = Router();
  const requireAuth = createAuthMiddleware(opts.lookup);

  router.post(
    "/api/v1/notifications/dispatch",
    requireAuth,
    requirePermission("post_announcement"),
    async (req, res) => {
      const parsed = dispatchSchema.safeParse(req.body);
      if (!parsed.success) {
        res.status(400).json({ error: "invalid_request", issues: parsed.error.issues });
        return;
      }

      const nowIso = new Date().toISOString();
      const { title, body, type, recipientUids, deepLink } = parsed.data;
      const safeDeepLink =
        deepLink && /^(\/|\/[^/][a-zA-Z0-9_./?=&%-]*)$/.test(deepLink)
          ? deepLink
          : undefined;

      const batch = opts.db.batch();
      const tokens: string[] = [];

      for (const uid of new Set(recipientUids)) {
        const ref = opts.db.collection("notifications").doc();
        batch.set(ref, {
          id: ref.id,
          recipientUid: uid,
          type,
          title,
          body,
          ...(safeDeepLink ? { deepLink: safeDeepLink } : {}),
          read: false,
          createdAt: nowIso,
        });

        const tokenSnap = await opts.db
          .collection("users")
          .doc(uid)
          .collection("private")
          .doc("tokens")
          .get();
        const fcmList = tokenSnap.data()?.fcmTokens;
        if (Array.isArray(fcmList)) {
          for (const t of fcmList) {
            if (typeof t === "string" && t.length >= 10) tokens.push(t);
          }
        }
      }

      const auditRef = opts.db.collection("audit_logs").doc();
      batch.set(auditRef, {
        id: auditRef.id,
        actorUid: req.principal!.uid,
        action: "dispatch_notification",
        targetPath: "notifications",
        createdAt: nowIso,
      });

      await batch.commit();

      let fcmSent = 0;
      if (tokens.length > 0) {
        try {
          const resp = await getMessaging().sendEachForMulticast({
            tokens: tokens.slice(0, 500),
            notification: { title, body },
          });
          fcmSent = resp.successCount;
        } catch {
          // Notification inbox documents are persisted even if FCM delivery fails.
        }
      }

      res.status(201).json({
        inboxCreated: new Set(recipientUids).size,
        fcmTokensTargeted: tokens.length,
        fcmSent,
      });
    }
  );

  return router;
}
