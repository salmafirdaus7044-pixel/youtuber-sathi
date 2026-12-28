import { Router } from "express";
import type { AppConfig } from "../config.js";

export function createHealthRouter(config: AppConfig): Router {
  const router = Router();

  router.get("/health", (_req, res) => {
    res.json({
      status: "ok",
      service: "youtuber-sathi-backend",
      brand: "The Umami Ledger",
      channelHandle: config.youtubeChannelHandle,
      timestamp: new Date().toISOString(),
      capabilities: config.capabilities,
      dataPolicy: "live_data_only_no_fabrication",
    });
  });

  router.get("/api/v1/status", (_req, res) => {
    res.json({
      phase: "phase-2-foundation",
      integrations: {
        foodTrends: {
          available: config.capabilities.youtubeApiConfigured,
          message: config.capabilities.youtubeApiConfigured
            ? "Ready"
            : "Data unavailable: live trend sources will be configured in Phase 5.",
        },
        nearbyPlaces: {
          available: config.capabilities.placesConfigured,
          message: config.capabilities.placesConfigured
            ? "Ready"
            : "Data unavailable: Google Places API key will be configured in Phase 5.",
        },
        youtubePublicStats: {
          available: config.capabilities.youtubeApiConfigured,
          message: config.capabilities.youtubeApiConfigured
            ? "Ready"
            : "Data unavailable: YouTube Data API v3 will be configured in Phase 6.",
        },
        youtubePrivateAnalytics: {
          available: config.capabilities.youtubeOAuthConfigured,
          message: config.capabilities.youtubeOAuthConfigured
            ? "OAuth ready (requires Owner authorization)"
            : "Data unavailable: Owner OAuth 2.0 Analytics access will be configured in Phase 6.",
        },
        aiAssistant: {
          available: config.capabilities.geminiConfigured,
          message: config.capabilities.geminiConfigured
            ? "Ready"
            : "Data unavailable: Gemini API will be configured in Phase 7.",
        },
      },
    });
  });

  return router;
}
