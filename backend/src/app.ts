import cors from "cors";
import express from "express";
import type { Firestore } from "firebase-admin/firestore";
import helmet from "helmet";
import type { AppConfig } from "./config.js";
import type { PrincipalLookup } from "./middleware/auth.js";
import { createAdminRouter } from "./routes/admin.js";
import { createAiRouter } from "./routes/ai.js";
import { createAuthRouter } from "./routes/auth.js";
import { createDiscoveryRouter } from "./routes/discovery.js";
import { createHealthRouter } from "./routes/health.js";
import { createNotificationsRouter } from "./routes/notifications.js";
import { createTeamActivityRouter } from "./routes/teamActivity.js";
import {
  createYouTubeRouter,
  type YouTubeCredentialStore,
} from "./routes/youtube.js";
import { AiReviewService } from "./services/aiReviewService.js";
import type { AuthService, TeamStore } from "./services/authService.js";
import { FoodTrendsService } from "./services/foodTrendsService.js";
import { PlacesService } from "./services/placesService.js";
import { YouTubeService } from "./services/youtubeService.js";

export interface AppDependencies {
  db?: Firestore;
  authService: AuthService;
  teamStore: TeamStore & PrincipalLookup;
  foodTrendsService?: FoodTrendsService;
  placesService?: PlacesService;
  youtubeService?: YouTubeService;
  youtubeCredStore?: YouTubeCredentialStore;
  aiReviewService?: AiReviewService;
}

export function createApp(config: AppConfig, deps?: AppDependencies) {
  const app = express();

  app.disable("x-powered-by");
  app.use(helmet());
  app.use(
    cors({
      origin: config.allowedOrigins.length > 0 ? config.allowedOrigins : false,
    })
  );
  app.use(express.json({ limit: "256kb" }));

  app.use(createHealthRouter(config));

  const extraFeeds = (process.env.FOOD_TRENDS_RSS_FEEDS ?? "")
    .split(",")
    .map((u) => u.trim())
    .filter(Boolean);
  const foodTrends =
    deps?.foodTrendsService ?? new FoodTrendsService(fetch, extraFeeds);
  const places =
    deps?.placesService ??
    new PlacesService(process.env.GOOGLE_PLACES_API_KEY ?? "");
  const youtubeService =
    deps?.youtubeService ??
    new YouTubeService({
      apiKey: process.env.YOUTUBE_API_KEY ?? "",
      oauthClientId: process.env.YOUTUBE_OAUTH_CLIENT_ID ?? "",
      oauthClientSecret: process.env.YOUTUBE_OAUTH_CLIENT_SECRET ?? "",
      oauthRedirectUri: process.env.YOUTUBE_OAUTH_REDIRECT_URI ?? "",
      defaultChannelHandle: config.youtubeChannelHandle,
    });
  const aiReviewService =
    deps?.aiReviewService ??
    new AiReviewService(
      process.env.GEMINI_API_KEY ?? "",
      process.env.GEMINI_MODEL ?? "gemini-2.5-flash"
    );

  app.use(createDiscoveryRouter(foodTrends, places));
  app.use(
    createYouTubeRouter({
      youtubeService,
      lookup: deps?.teamStore,
      credentialStore: deps?.youtubeCredStore,
      tokenEncryptionKey: process.env.TOKEN_ENCRYPTION_KEY ?? "",
      oauthClientId: process.env.YOUTUBE_OAUTH_CLIENT_ID ?? "",
      oauthRedirectUri: process.env.YOUTUBE_OAUTH_REDIRECT_URI ?? "",
    })
  );
  app.use(createAiRouter(aiReviewService));

  if (deps) {
    app.use(createAuthRouter(deps.authService));
    app.use(createAdminRouter(deps.authService, deps.teamStore));
    if (deps.db) {
      app.use(
        createNotificationsRouter({
          db: deps.db,
          lookup: deps.teamStore,
        })
      );
      app.use(
        createTeamActivityRouter({
          db: deps.db,
          lookup: deps.teamStore,
        })
      );
    }
  }

  // Explicit 404 for unimplemented/unknown routes (no fake responses).
  app.use((_req, res) => {
    res.status(404).json({ error: "not_found" });
  });

  return app;
}
