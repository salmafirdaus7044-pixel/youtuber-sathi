export interface AppConfig {
  port: number;
  nodeEnv: string;
  gcpProjectId: string;
  firestoreDatabaseId: string;
  ownerEmail: string;
  allowedOrigins: string[];
  youtubeChannelHandle: string;
  youtubeChannelUrl: string;
  capabilities: {
    placesConfigured: boolean;
    youtubeApiConfigured: boolean;
    youtubeOAuthConfigured: boolean;
    geminiConfigured: boolean;
  };
}

export function loadConfig(env: NodeJS.ProcessEnv = process.env): AppConfig {
  const port = Number.parseInt(env.PORT ?? "8080", 10);
  if (!Number.isInteger(port) || port <= 0 || port > 65535) {
    throw new Error(`Invalid PORT value: ${env.PORT}`);
  }

  const allowedOrigins = (env.ALLOWED_ORIGINS ?? "")
    .split(",")
    .map((v) => v.trim())
    .filter(Boolean);

  return {
    port,
    nodeEnv: env.NODE_ENV ?? "development",
    gcpProjectId: env.GCP_PROJECT_ID ?? "responsive-correlate-84flp",
    firestoreDatabaseId: env.FIRESTORE_DATABASE_ID ?? "youtuber-sathi-db",
    ownerEmail: (env.OWNER_EMAIL ?? "").trim().toLowerCase(),
    allowedOrigins,
    youtubeChannelHandle: env.YOUTUBE_CHANNEL_HANDLE ?? "@theumamiledger",
    youtubeChannelUrl:
      env.YOUTUBE_CHANNEL_URL ?? "https://youtube.com/@theumamiledger",
    capabilities: {
      placesConfigured: Boolean(env.GOOGLE_PLACES_API_KEY?.trim()),
      youtubeApiConfigured: Boolean(env.YOUTUBE_API_KEY?.trim()),
      youtubeOAuthConfigured: Boolean(
        env.YOUTUBE_OAUTH_CLIENT_ID?.trim() &&
          env.YOUTUBE_OAUTH_CLIENT_SECRET?.trim() &&
          env.YOUTUBE_OAUTH_REDIRECT_URI?.trim()
      ),
      geminiConfigured: Boolean(env.GEMINI_API_KEY?.trim()),
    },
  };
}
