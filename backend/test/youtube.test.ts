import assert from "node:assert/strict";
import { describe, it } from "node:test";
import { decryptToken, encryptToken } from "../dist/services/tokenCrypto.js";
import {
  YouTubeService,
  buildYouTubeOAuthUrl,
} from "../dist/services/youtubeService.js";

describe("Token encryption (AES-256-GCM)", () => {
  it("encrypts and decrypts OAuth refresh tokens round-trip", () => {
    const secret = "a-very-strong-encryption-secret-key";
    const original = "1//0gExampleRefreshTokenValue";
    const encrypted = encryptToken(original, secret);
    assert.notEqual(encrypted, original);
    assert.equal(encrypted.includes(original), false);
    assert.equal(decryptToken(encrypted, secret), original);
  });

  it("rejects weak keys and tampered payloads", () => {
    assert.throws(() => encryptToken("tok", "short"));
    const enc = encryptToken("tok", "strong-secret-key-123456");
    const [iv, tag, data] = enc.split(".");
    const flipped = (data![0] === "A" ? "B" : "A") + data!.slice(1);
    assert.throws(() => decryptToken(`${iv}.${tag}.${flipped}`, "strong-secret-key-123456"));
  });
});

describe("YouTubeService", () => {
  it("forces account picker and consent so Owner can pick another Google account", () => {
    const url = buildYouTubeOAuthUrl(
      {
        oauthClientId: "test-client-id.apps.googleusercontent.com",
        oauthRedirectUri: "https://example.run.app/api/v1/youtube/oauth/callback",
      },
      "csrf-state-123"
    );
    const parsed = new URL(url);
    assert.equal(parsed.searchParams.get("prompt"), "select_account consent");
    assert.equal(parsed.searchParams.get("access_type"), "offline");
    assert.equal(parsed.searchParams.get("state"), "csrf-state-123");
    assert.match(parsed.searchParams.get("scope") ?? "", /yt-analytics\.readonly/);
  });

  it("reports unavailable honestly when API key is missing and never mixes public/private scopes", async () => {
    const svc = new YouTubeService({
      apiKey: "",
      oauthClientId: "",
      oauthClientSecret: "",
      oauthRedirectUri: "",
      defaultChannelHandle: "@theumamiledger",
    });
    const pub = await svc.fetchPublicChannel();
    assert.equal(pub.status, "unavailable");
    assert.equal(pub.metricScope, "PUBLIC_DATA_API");

    const priv = await svc.fetchPrivateAnalyticsSummary(null, null, "2026-12-01", "2026-12-28");
    assert.equal(priv.status, "requires_owner_auth");
    assert.equal(priv.metricScope, "PRIVATE_OWNER_ANALYTICS");
  });

  it("maps public channel and video stats cleanly from Data API v3", async () => {
    const svc = new YouTubeService(
      {
        apiKey: "fake-key",
        oauthClientId: "",
        oauthClientSecret: "",
        oauthRedirectUri: "",
        defaultChannelHandle: "@theumamiledger",
      },
      async (url) => {
        if (url.includes("/channels?")) {
          return {
            ok: true,
            status: 200,
            async json() {
              return {
                items: [
                  {
                    id: "UC123",
                    snippet: { title: "The Umami Ledger" },
                    statistics: { subscriberCount: "1200", videoCount: "15", viewCount: "45000" },
                    contentDetails: { relatedPlaylists: { uploads: "UU123" } },
                  },
                ],
              };
            },
          };
        }
        if (url.includes("/playlistItems?")) {
          return {
            ok: true,
            status: 200,
            async json() {
              return { items: [{ contentDetails: { videoId: "vid1" } }] };
            },
          };
        }
        return {
          ok: true,
          status: 200,
          async json() {
            return {
              items: [
                {
                  id: "vid1",
                  snippet: { title: "Kolkata Biryani Trail", publishedAt: "2026-12-20T10:00:00Z" },
                  statistics: { viewCount: "5400", likeCount: "320", commentCount: "42" },
                },
              ],
            };
          },
        };
      }
    );

    const res = await svc.fetchPublicChannel();
    assert.equal(res.status, "available");
    assert.equal(res.channelId, "UC123");
    assert.equal(res.latestVideos.length, 1);
    assert.equal(res.latestVideos[0]?.views, 5400);
  });
});
