import { Router } from "express";
import { FieldValue, type Firestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { z } from "zod";
import {
  type PrincipalLookup,
  createAuthMiddleware,
  requirePermission,
} from "../middleware/auth.js";
import {
  computeLiveTeamCounts,
  deliverActivationToMember,
  type MemberPresenceDoc,
} from "../services/activationService.js";

const createActivationSchema = z.object({
  title: z.string().min(2).max(160),
  reason: z.string().min(2).max(1000),
  meetingTime: z.string().max(120).optional(),
  locationName: z.string().max(200).optional(),
  targetUids: z.array(z.string().min(1).max(128)).max(200).optional(),
});

export function createTeamActivityRouter(opts: {
  db: Firestore;
  lookup: PrincipalLookup;
}): Router {
  const router = Router();
  const requireAuth = createAuthMiddleware(opts.lookup);

  // Live team counts & activity overview (strictly Owner or Team Leader/Admin)
  router.get(
    "/api/v1/team/activity-summary",
    requireAuth,
    requirePermission("post_announcement"),
    async (_req, res) => {
      const todayKey = new Date().toISOString().slice(0, 10);
      const [usersSnap, presenceSnap, attendanceSnap] = await Promise.all([
        opts.db.collection("users").where("active", "==", true).limit(300).get(),
        opts.db.collection("presence").limit(300).get(),
        opts.db
          .collection("attendance")
          .where("dateKey", "==", todayKey)
          .where("status", "==", "checked_in")
          .limit(300)
          .get(),
      ]);

      const activeMemberUids = usersSnap.docs.map((d) => d.id);
      const presencesByUid = new Map<string, MemberPresenceDoc>();
      for (const doc of presenceSnap.docs) {
        presencesByUid.set(doc.id, doc.data() as MemberPresenceDoc);
      }
      const checkedInUidsToday = new Set(
        attendanceSnap.docs.map((d) => String(d.data().uid ?? ""))
      );

      const counts = computeLiveTeamCounts({
        activeMemberUids,
        presencesByUid,
        checkedInUidsToday,
      });

      res.json({
        counts,
        dateKey: todayKey,
        dataSource: "live_firestore",
      });
    }
  );

  // Server-side Team Activation Alert trigger with per-member FCM delivery receipts
  router.post(
    "/api/v1/team/activation-alerts",
    requireAuth,
    requirePermission("post_announcement"),
    async (req, res) => {
      const parsed = createActivationSchema.safeParse(req.body);
      if (!parsed.success) {
        res.status(400).json({ error: "invalid_request", issues: parsed.error.issues });
        return;
      }

      const actor = req.principal!;
      const actorDoc = await opts.db.collection("users").doc(actor.uid).get();
      const actorName = String(actorDoc.data()?.displayName ?? actor.email);
      const nowIso = new Date().toISOString();

      let targetUids = parsed.data.targetUids?.filter(Boolean) ?? [];
      if (targetUids.length === 0) {
        const usersSnap = await opts.db
          .collection("users")
          .where("active", "==", true)
          .limit(200)
          .get();
        targetUids = usersSnap.docs.map((d) => d.id);
      }
      const uniqueTargets = Array.from(new Set(targetUids));
      if (uniqueTargets.length === 0) {
        res.status(400).json({ error: "no_target_members" });
        return;
      }

      const alertRef = opts.db.collection("activation_alerts").doc();
      const alertId = alertRef.id;
      const deepLink = `youtubersathi://team/activation/${alertId}`;

      const timePart = parsed.data.meetingTime?.trim()
        ? ` · Time: ${parsed.data.meetingTime.trim()}`
        : "";
      const bodyText = `${parsed.data.reason.trim()}${timePart}`.slice(0, 500);

      await alertRef.set({
        id: alertId,
        title: parsed.data.title.trim(),
        reason: parsed.data.reason.trim(),
        ...(parsed.data.meetingTime?.trim()
          ? { meetingTime: parsed.data.meetingTime.trim() }
          : {}),
        ...(parsed.data.locationName?.trim()
          ? { locationName: parsed.data.locationName.trim() }
          : {}),
        createdBy: actor.uid,
        createdByName: actorName,
        createdByRole: actor.role === "owner" ? "owner" : "admin",
        targetCount: uniqueTargets.length,
        status: "active",
        createdAt: nowIso,
        updatedAt: nowIso,
      });

      const messaging = getMessaging();
      const pushAdapter = {
        async sendToTokens(msg: {
          tokens: string[];
          title: string;
          body: string;
          alertId: string;
          deepLink: string;
        }) {
          const resp = await messaging.sendEachForMulticast({
            tokens: msg.tokens.slice(0, 500),
            notification: { title: msg.title, body: msg.body },
            data: {
              type: "team_activation",
              alertId: msg.alertId,
              deepLink: msg.deepLink,
            },
            android: {
              priority: "high",
              notification: {
                channelId: "team_activation_urgent",
              },
            },
          });
          if (resp.successCount > 0) return { ok: true };
          const firstErr = resp.responses.find((r) => !r.success)?.error?.message;
          return { ok: false, error: firstErr ?? "All device tokens rejected." };
        },
      };

      let sentCount = 0;
      let failedCount = 0;
      let noTokenCount = 0;

      const batch = opts.db.batch();
      for (const uid of uniqueTargets) {
        const tokenSnap = await opts.db
          .collection("users")
          .doc(uid)
          .collection("private")
          .doc("tokens")
          .get();
        const rawTokens = tokenSnap.data()?.fcmTokens;
        const tokens = Array.isArray(rawTokens)
          ? rawTokens.filter((t): t is string => typeof t === "string")
          : [];

        const receipt = await deliverActivationToMember({
          uid,
          tokens,
          title: parsed.data.title.trim(),
          body: bodyText,
          alertId,
          deepLink,
          nowIso,
          push: pushAdapter,
        });

        if (receipt.deliveryStatus === "sent") sentCount += 1;
        else if (receipt.deliveryStatus === "failed") failedCount += 1;
        else if (receipt.deliveryStatus === "no_token") noTokenCount += 1;

        batch.set(alertRef.collection("recipients").doc(uid), {
          ...receipt,
          updatedAt: FieldValue.serverTimestamp(),
        });

        const notifRef = opts.db.collection("notifications").doc();
        batch.set(notifRef, {
          id: notifRef.id,
          recipientUid: uid,
          type: "announcement",
          title: parsed.data.title.trim(),
          body: bodyText,
          deepLink,
          read: false,
          createdAt: nowIso,
        });
      }

      const auditRef = opts.db.collection("audit_logs").doc();
      batch.set(auditRef, {
        id: auditRef.id,
        actorUid: actor.uid,
        action: "create_activation_alert",
        targetPath: `activation_alerts/${alertId}`,
        createdAt: nowIso,
      });

      await batch.commit();

      res.status(201).json({
        alertId,
        deepLink,
        targetCount: uniqueTargets.length,
        deliverySummary: {
          sent: sentCount,
          failed: failedCount,
          noToken: noTokenCount,
        },
      });
    }
  );

  router.post(
    "/api/v1/team/activation-alerts/:alertId/close",
    requireAuth,
    requirePermission("post_announcement"),
    async (req, res) => {
      const alertId = String(req.params.alertId ?? "").trim();
      if (!/^[A-Za-z0-9_-]{1,128}$/.test(alertId)) {
        res.status(400).json({ error: "invalid_alert_id" });
        return;
      }
      const ref = opts.db.collection("activation_alerts").doc(alertId);
      const snap = await ref.get();
      if (!snap.exists) {
        res.status(404).json({ error: "alert_not_found" });
        return;
      }
      const nowIso = new Date().toISOString();
      await ref.update({ status: "closed", updatedAt: nowIso });
      res.json({ alertId, status: "closed", updatedAt: nowIso });
    }
  );

  return router;
}
