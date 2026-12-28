import type { Firestore } from "firebase-admin/firestore";
import type { YouTubeCredentialStore } from "../routes/youtube.js";

/**
 * Server-only Firestore store for encrypted YouTube OAuth refresh tokens and CSRF states.
 * Uses a dedicated server-only collection (`_server_secrets`) blocked from all client reads/writes
 * by firestore.rules default deny!
 */
export class FirestoreYouTubeCredentialStore implements YouTubeCredentialStore {
  private readonly db: Firestore;

  constructor(db: Firestore) {
    this.db = db;
  }

  async getEncryptedToken() {
    const snap = await this.db.collection("_server_secrets").doc("youtube_oauth").get();
    if (!snap.exists) return null;
    const d = snap.data() as any;
    return {
      channelId: String(d.channelId ?? ""),
      channelTitle: String(d.channelTitle ?? ""),
      customUrl: typeof d.customUrl === "string" ? d.customUrl : null,
      encryptedRefreshToken: String(d.encryptedRefreshToken ?? ""),
      connectedAt: String(d.connectedAt ?? ""),
    };
  }

  async saveConnectedChannel(input: {
    channelId: string;
    channelTitle: string;
    customUrl: string | null;
    encryptedRefreshToken: string;
    connectedAt: string;
  }) {
    await this.db.collection("_server_secrets").doc("youtube_oauth").set(input);
    await this.db
      .collection("settings")
      .doc("channel")
      .set(
        {
          channelId: input.channelId,
          channelHandle: input.customUrl ?? "@theumamiledger",
          youtubeConnected: true,
          updatedAt: input.connectedAt,
        },
        { merge: true }
      );
  }

  async clearConnectedChannel() {
    await this.db.collection("_server_secrets").doc("youtube_oauth").delete();
    await this.db
      .collection("settings")
      .doc("channel")
      .set(
        {
          youtubeConnected: false,
          updatedAt: new Date().toISOString(),
        },
        { merge: true }
      );
  }

  async saveOAuthState(state: string, ownerUid: string, expiresAtMs: number) {
    await this.db
      .collection("_server_secrets")
      .doc(`oauth_state_${state}`)
      .set({ ownerUid, expiresAtMs });
  }

  async consumeOAuthState(state: string) {
    const ref = this.db.collection("_server_secrets").doc(`oauth_state_${state}`);
    return this.db.runTransaction(async (tx) => {
      const snap = await tx.get(ref);
      if (!snap.exists) return null;
      const data = snap.data() as { ownerUid?: string; expiresAtMs?: number };
      tx.delete(ref);
      if (!data.ownerUid || !data.expiresAtMs || Date.now() > data.expiresAtMs) {
        return null;
      }
      return { ownerUid: data.ownerUid };
    });
  }
}
