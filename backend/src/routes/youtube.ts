import { randomBytes } from "node:crypto";
import { Router } from "express";
import {
  type PrincipalLookup,
  createAuthMiddleware,
  requirePermission,
} from "../middleware/auth.js";
import {
  type YouTubeService,
  buildYouTubeOAuthUrl,
} from "../services/youtubeService.js";
import { decryptToken, encryptToken } from "./tokenCryptoStoreHelper.js";

export interface YouTubeCredentialStore {
  getEncryptedToken(): Promise<{
    channelId: string;
    channelTitle: string;
    customUrl: string | null;
    encryptedRefreshToken: string;
    connectedAt: string;
  } | null>;
  saveConnectedChannel(input: {
    channelId: string;
    channelTitle: string;
    customUrl: string | null;
    encryptedRefreshToken: string;
    connectedAt: string;
  }): Promise<void>;
  clearConnectedChannel(): Promise<void>;
  saveOAuthState(state: string, ownerUid: string, expiresAtMs: number): Promise<void>;
  consumeOAuthState(state: string): Promise<{ ownerUid: string } | null>;
}

export function createYouTubeRouter(opts: {
  youtubeService: YouTubeService;
  lookup?: PrincipalLookup;
  credentialStore?: YouTubeCredentialStore;
  tokenEncryptionKey: string;
  oauthClientId: string;
  oauthRedirectUri: string;
}): Router {
  const router = Router();

  // Public stats (clearly labeled PUBLIC_DATA_API)
  router.get("/api/v1/youtube/public/channel", async (req, res) => {
    const handle = typeof req.query.handle === "string" ? req.query.handle : undefined;
    const result = await opts.youtubeService.fetchPublicChannel(handle);
    res.json(result);
  });

  if (opts.lookup && opts.credentialStore) {
    const requireAuth = createAuthMiddleware(opts.lookup);
    const credStore = opts.credentialStore;

    // Owner-only: Start OAuth 2.0 flow with select_account consent (for OTHER Google account!)
    router.post(
      "/api/v1/youtube/oauth/start",
      requireAuth,
      requirePermission("connect_youtube_oauth"),
      async (req, res) => {
        if (!opts.youtubeService.isOAuthConfigured || !opts.tokenEncryptionKey) {
          res.status(503).json({
            status: "unavailable",
            error: "youtube_oauth_not_configured",
            message:
              "YouTube OAuth client ID, secret, redirect URI, and TOKEN_ENCRYPTION_KEY must be configured on Cloud Run first.",
          });
          return;
        }
        const state = randomBytes(24).toString("base64url");
        await credStore.saveOAuthState(state, req.principal!.uid, Date.now() + 10 * 60_000);
        const authUrl = buildYouTubeOAuthUrl(
          {
            oauthClientId: opts.oauthClientId,
            oauthRedirectUri: opts.oauthRedirectUri,
          },
          state
        );
        res.json({
          authUrl,
          note: "Open this link in any browser, sign in with the Google account that manages your chosen YouTube channel, and select that channel.",
        });
      }
    );

    // OAuth callback (exchanges code server-side, lists channels, stores encrypted refresh token)
    router.get("/api/v1/youtube/oauth/callback", async (req, res) => {
      const code = typeof req.query.code === "string" ? req.query.code : "";
      const state = typeof req.query.state === "string" ? req.query.state : "";
      if (!code || !state) {
        res.status(400).send("Missing OAuth code or state.");
        return;
      }

      const validState = await credStore.consumeOAuthState(state);
      if (!validState) {
        res.status(400).send("Invalid or expired OAuth state. Start again from the app.");
        return;
      }

      try {
        const tokens = await opts.youtubeService.exchangeAuthCode(code);
        if (!tokens.refreshToken) {
          res
            .status(400)
            .send("Google did not return a refresh token. Retry and grant offline access.");
          return;
        }
        const channels = await opts.youtubeService.listAuthorizedChannels(tokens.accessToken);
        const primary = channels[0];
        if (!primary) {
          res
            .status(404)
            .send("No YouTube channel was found under the selected Google account.");
          return;
        }

        const encrypted = encryptToken(tokens.refreshToken, opts.tokenEncryptionKey);
        await credStore.saveConnectedChannel({
          channelId: primary.channelId,
          channelTitle: primary.title,
          customUrl: primary.customUrl,
          encryptedRefreshToken: encrypted,
          connectedAt: new Date().toISOString(),
        });

        res
          .status(200)
          .send(
            `Connected YouTube channel: ${primary.title} (${primary.channelId}). You can safely return to YouTuber Sathi.`
          );
      } catch (err) {
        res
          .status(502)
          .send(`YouTube authorization failed: ${err instanceof Error ? err.message : "unknown"}`);
      }
    });

    // Owner-only: Private analytics summary
    router.get(
      "/api/v1/youtube/analytics/summary",
      requireAuth,
      requirePermission("view_private_youtube_analytics"),
      async (req, res) => {
        const end = new Date();
        const start = new Date(end.getTime() - 28 * 24 * 60 * 60 * 1000);
        const startDate =
          typeof req.query.startDate === "string"
            ? req.query.startDate
            : start.toISOString().slice(0, 10);
        const endDate =
          typeof req.query.endDate === "string"
            ? req.query.endDate
            : end.toISOString().slice(0, 10);

        const stored = await credStore.getEncryptedToken();
        if (!stored) {
          const result = await opts.youtubeService.fetchPrivateAnalyticsSummary(
            null,
            null,
            startDate,
            endDate
          );
          res.json(result);
          return;
        }

        try {
          const refreshToken = decryptToken(
            stored.encryptedRefreshToken,
            opts.tokenEncryptionKey
          );
          const accessToken = await opts.youtubeService.refreshAccessToken(refreshToken);
          const result = await opts.youtubeService.fetchPrivateAnalyticsSummary(
            accessToken,
            stored.channelId,
            startDate,
            endDate
          );
          res.json(result);
        } catch {
          res.status(502).json({
            status: "unavailable",
            message:
              "Data unavailable: stored YouTube OAuth token could not be refreshed. Reconnect your channel.",
            metricScope: "PRIVATE_OWNER_ANALYTICS",
          });
        }
      }
    );

    router.delete(
      "/api/v1/youtube/oauth/disconnect",
      requireAuth,
      requirePermission("connect_youtube_oauth"),
      async (_req, res) => {
        await credStore.clearConnectedChannel();
        res.json({ disconnected: true });
      }
    );
  }

  return router;
}
