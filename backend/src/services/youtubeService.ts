export const YOUTUBE_OAUTH_SCOPES = [
  "https://www.googleapis.com/auth/youtube.readonly",
  "https://www.googleapis.com/auth/yt-analytics.readonly",
] as const;

export interface PublicVideoStat {
  videoId: string;
  title: string;
  publishedAt: string;
  thumbnailUrl: string | null;
  views: number | null;
  likes: number | null;
  comments: number | null;
  metricScope: "PUBLIC_DATA_API";
}

export interface PublicChannelResponse {
  status: "available" | "unavailable";
  channelHandle: string;
  channelId: string | null;
  channelTitle: string | null;
  subscriberCount: number | null;
  videoCount: number | null;
  viewCount: number | null;
  latestVideos: PublicVideoStat[];
  message: string;
  fetchedAt: string;
  metricScope: "PUBLIC_DATA_API";
}

export interface PrivateAnalyticsResponse {
  status: "available" | "requires_owner_auth" | "unavailable";
  channelId: string | null;
  dateRange: { startDate: string; endDate: string } | null;
  metrics: {
    views: number | null;
    estimatedMinutesWatched: number | null;
    averageViewDurationSeconds: number | null;
    averageViewPercentage: number | null;
    subscribersGained: number | null;
    subscribersLost: number | null;
    impressions: number | null;
    clickThroughRatePercent: number | null;
  };
  message: string;
  fetchedAt: string;
  metricScope: "PRIVATE_OWNER_ANALYTICS";
}

export interface ConnectedYouTubeChannel {
  channelId: string;
  title: string;
  customUrl: string | null;
  thumbnailUrl: string | null;
}

export interface YouTubeServiceConfig {
  apiKey: string;
  oauthClientId: string;
  oauthClientSecret: string;
  oauthRedirectUri: string;
  defaultChannelHandle: string;
}

/**
 * Generates Google OAuth 2.0 URL explicitly forcing account selection and consent
 * so the Owner can connect a DIFFERENT Google Account / Brand Account channel that is
 * NOT logged into their phone's YouTube app.
 */
export function buildYouTubeOAuthUrl(
  cfg: Pick<YouTubeServiceConfig, "oauthClientId" | "oauthRedirectUri">,
  stateToken: string
): string {
  if (!cfg.oauthClientId.trim() || !cfg.oauthRedirectUri.trim()) {
    throw new Error("YouTube OAuth client configuration is missing.");
  }
  const params = new URLSearchParams({
    client_id: cfg.oauthClientId.trim(),
    redirect_uri: cfg.oauthRedirectUri.trim(),
    response_type: "code",
    access_type: "offline",
    include_granted_scopes: "true",
    // CRITICAL: force Google account picker & Brand Account channel consent
    prompt: "select_account consent",
    scope: YOUTUBE_OAUTH_SCOPES.join(" "),
    state: stateToken,
  });
  return `https://accounts.google.com/o/oauth2/v2/auth?${params.toString()}`;
}

export interface SimpleFetch {
  (
    url: string,
    init?: {
      method?: string;
      headers?: Record<string, string>;
      body?: string;
      signal?: AbortSignal;
    }
  ): Promise<{
    ok: boolean;
    status: number;
    json(): Promise<any>;
  }>;
}

export class YouTubeService {
  private readonly cfg: YouTubeServiceConfig;
  private readonly fetchImpl: SimpleFetch;

  constructor(cfg: YouTubeServiceConfig, fetchImpl: SimpleFetch = fetch) {
    this.cfg = cfg;
    this.fetchImpl = fetchImpl;
  }

  get isOAuthConfigured(): boolean {
    return Boolean(
      this.cfg.oauthClientId.trim() &&
        this.cfg.oauthClientSecret.trim() &&
        this.cfg.oauthRedirectUri.trim()
    );
  }

  async fetchPublicChannel(
    channelHandleOrId?: string
  ): Promise<PublicChannelResponse> {
    const fetchedAt = new Date().toISOString();
    const target = (channelHandleOrId ?? this.cfg.defaultChannelHandle).trim();

    if (!this.cfg.apiKey.trim()) {
      return {
        status: "unavailable",
        channelHandle: target,
        channelId: null,
        channelTitle: null,
        subscriberCount: null,
        videoCount: null,
        viewCount: null,
        latestVideos: [],
        message:
          "Data unavailable: YouTube Data API v3 key is not configured on the backend yet.",
        fetchedAt,
        metricScope: "PUBLIC_DATA_API",
      };
    }

    try {
      const lookupParam = target.startsWith("UC")
        ? `id=${encodeURIComponent(target)}`
        : `forHandle=${encodeURIComponent(target.replace(/^@/, ""))}`;

      const chResp = await this.fetchImpl(
        `https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics,contentDetails&${lookupParam}&key=${encodeURIComponent(this.cfg.apiKey)}`
      );
      if (!chResp.ok) {
        return this.unavailablePublic(
          target,
          fetchedAt,
          `Data unavailable: YouTube Data API v3 returned HTTP ${chResp.status}.`
        );
      }

      const chJson = await chResp.json();
      const ch = chJson.items?.[0];
      if (!ch) {
        return this.unavailablePublic(
          target,
          fetchedAt,
          `Data unavailable: channel "${target}" was not returned by YouTube Data API v3.`
        );
      }

      const uploadsPlaylist = ch.contentDetails?.relatedPlaylists?.uploads as
        | string
        | undefined;
      const latestVideos: PublicVideoStat[] = [];

      if (uploadsPlaylist) {
        const plResp = await this.fetchImpl(
          `https://www.googleapis.com/youtube/v3/playlistItems?part=snippet,contentDetails&maxResults=10&playlistId=${encodeURIComponent(uploadsPlaylist)}&key=${encodeURIComponent(this.cfg.apiKey)}`
        );
        if (plResp.ok) {
          const plJson = await plResp.json();
          const ids: string[] = (plJson.items ?? [])
            .map((it: any) => it.contentDetails?.videoId)
            .filter((v: unknown): v is string => typeof v === "string" && v.length > 0);

          if (ids.length > 0) {
            const vResp = await this.fetchImpl(
              `https://www.googleapis.com/youtube/v3/videos?part=snippet,statistics&id=${encodeURIComponent(ids.join(","))}&key=${encodeURIComponent(this.cfg.apiKey)}`
            );
            if (vResp.ok) {
              const vJson = await vResp.json();
              for (const v of vJson.items ?? []) {
                latestVideos.push({
                  videoId: String(v.id ?? ""),
                  title: String(v.snippet?.title ?? "Untitled"),
                  publishedAt: String(v.snippet?.publishedAt ?? ""),
                  thumbnailUrl:
                    v.snippet?.thumbnails?.medium?.url ??
                    v.snippet?.thumbnails?.default?.url ??
                    null,
                  views: parseNullableInt(v.statistics?.viewCount),
                  likes: parseNullableInt(v.statistics?.likeCount),
                  comments: parseNullableInt(v.statistics?.commentCount),
                  metricScope: "PUBLIC_DATA_API",
                });
              }
            }
          }
        }
      }

      return {
        status: "available",
        channelHandle: target,
        channelId: ch.id ?? null,
        channelTitle: ch.snippet?.title ?? null,
        subscriberCount: ch.statistics?.hiddenSubscriberCount
          ? null
          : parseNullableInt(ch.statistics?.subscriberCount),
        videoCount: parseNullableInt(ch.statistics?.videoCount),
        viewCount: parseNullableInt(ch.statistics?.viewCount),
        latestVideos,
        message: "Live public channel stats loaded from YouTube Data API v3.",
        fetchedAt,
        metricScope: "PUBLIC_DATA_API",
      };
    } catch {
      return this.unavailablePublic(
        target,
        fetchedAt,
        "Data unavailable: failed to contact YouTube Data API v3."
      );
    }
  }

  async exchangeAuthCode(code: string): Promise<{
    accessToken: string;
    refreshToken: string | null;
    expiresIn: number;
  }> {
    const body = new URLSearchParams({
      code,
      client_id: this.cfg.oauthClientId,
      client_secret: this.cfg.oauthClientSecret,
      redirect_uri: this.cfg.oauthRedirectUri,
      grant_type: "authorization_code",
    });
    const resp = await this.fetchImpl("https://oauth2.googleapis.com/token", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: body.toString(),
    });
    if (!resp.ok) {
      throw new Error(`OAuth token exchange failed with HTTP ${resp.status}.`);
    }
    const data = await resp.json();
    return {
      accessToken: String(data.access_token ?? ""),
      refreshToken:
        typeof data.refresh_token === "string" ? data.refresh_token : null,
      expiresIn: Number(data.expires_in ?? 3600),
    };
  }

  async refreshAccessToken(refreshToken: string): Promise<string> {
    const body = new URLSearchParams({
      refresh_token: refreshToken,
      client_id: this.cfg.oauthClientId,
      client_secret: this.cfg.oauthClientSecret,
      grant_type: "refresh_token",
    });
    const resp = await this.fetchImpl("https://oauth2.googleapis.com/token", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: body.toString(),
    });
    if (!resp.ok) {
      throw new Error(`OAuth token refresh failed with HTTP ${resp.status}.`);
    }
    const data = await resp.json();
    return String(data.access_token ?? "");
  }

  async listAuthorizedChannels(
    accessToken: string
  ): Promise<ConnectedYouTubeChannel[]> {
    const resp = await this.fetchImpl(
      "https://www.googleapis.com/youtube/v3/channels?part=snippet&mine=true&maxResults=25",
      {
        headers: { Authorization: `Bearer ${accessToken}` },
      }
    );
    if (!resp.ok) {
      throw new Error(`Failed to list authorized channels (HTTP ${resp.status}).`);
    }
    const json = await resp.json();
    return (json.items ?? []).map((ch: any) => ({
      channelId: String(ch.id ?? ""),
      title: String(ch.snippet?.title ?? "Unnamed Channel"),
      customUrl:
        typeof ch.snippet?.customUrl === "string"
          ? ch.snippet.customUrl
          : null,
      thumbnailUrl: ch.snippet?.thumbnails?.default?.url ?? null,
    }));
  }

  async fetchPrivateAnalyticsSummary(
    accessToken: string | null,
    channelId: string | null,
    startDate: string,
    endDate: string
  ): Promise<PrivateAnalyticsResponse> {
    const fetchedAt = new Date().toISOString();
    const emptyMetrics = {
      views: null,
      estimatedMinutesWatched: null,
      averageViewDurationSeconds: null,
      averageViewPercentage: null,
      subscribersGained: null,
      subscribersLost: null,
      impressions: null,
      clickThroughRatePercent: null,
    };

    if (!accessToken || !channelId) {
      return {
        status: "requires_owner_auth",
        channelId: null,
        dateRange: null,
        metrics: emptyMetrics,
        message:
          "Owner OAuth 2.0 authorization required. Sign in with the Google account that owns your target YouTube channel (account picker enabled).",
        fetchedAt,
        metricScope: "PRIVATE_OWNER_ANALYTICS",
      };
    }

    try {
      const metricsQuery =
        "views,estimatedMinutesWatched,averageViewDuration,averageViewPercentage,subscribersGained,subscribersLost";
      const url = `https://youtubeanalytics.googleapis.com/v2/reports?ids=channel==${encodeURIComponent(channelId)}&startDate=${encodeURIComponent(startDate)}&endDate=${encodeURIComponent(endDate)}&metrics=${encodeURIComponent(metricsQuery)}`;

      const resp = await this.fetchImpl(url, {
        headers: { Authorization: `Bearer ${accessToken}` },
      });
      if (!resp.ok) {
        return {
          status: "unavailable",
          channelId,
          dateRange: { startDate, endDate },
          metrics: emptyMetrics,
          message: `Data unavailable: YouTube Analytics API returned HTTP ${resp.status}.`,
          fetchedAt,
          metricScope: "PRIVATE_OWNER_ANALYTICS",
        };
      }

      const json = await resp.json();
      const row = json.rows?.[0] as Array<number | string> | undefined;
      return {
        status: row ? "available" : "unavailable",
        channelId,
        dateRange: { startDate, endDate },
        metrics: row
          ? {
              views: parseNullableNumber(row[0]),
              estimatedMinutesWatched: parseNullableNumber(row[1]),
              averageViewDurationSeconds: parseNullableNumber(row[2]),
              averageViewPercentage: parseNullableNumber(row[3]),
              subscribersGained: parseNullableNumber(row[4]),
              subscribersLost: parseNullableNumber(row[5]),
              // Impressions & CTR require YouTube Reporting API reach reports; kept explicitly null unless supplied.
              impressions: null,
              clickThroughRatePercent: null,
            }
          : emptyMetrics,
        message: row
          ? "Private analytics loaded from YouTube Analytics API. Impressions/CTR require YouTube Reporting API reach reports and are not estimated."
          : "No analytics rows returned for this date range.",
        fetchedAt,
        metricScope: "PRIVATE_OWNER_ANALYTICS",
      };
    } catch {
      return {
        status: "unavailable",
        channelId,
        dateRange: { startDate, endDate },
        metrics: emptyMetrics,
        message: "Data unavailable: failed to contact YouTube Analytics API.",
        fetchedAt,
        metricScope: "PRIVATE_OWNER_ANALYTICS",
      };
    }
  }

  private unavailablePublic(
    channelHandle: string,
    fetchedAt: string,
    message: string
  ): PublicChannelResponse {
    return {
      status: "unavailable",
      channelHandle,
      channelId: null,
      channelTitle: null,
      subscriberCount: null,
      videoCount: null,
      viewCount: null,
      latestVideos: [],
      message,
      fetchedAt,
      metricScope: "PUBLIC_DATA_API",
    };
  }
}

function parseNullableInt(raw: unknown): number | null {
  if (raw === undefined || raw === null || raw === "") return null;
  const n = Number.parseInt(String(raw), 10);
  return Number.isFinite(n) ? n : null;
}

function parseNullableNumber(raw: unknown): number | null {
  if (raw === undefined || raw === null || raw === "") return null;
  const n = Number(raw);
  return Number.isFinite(n) ? n : null;
}
