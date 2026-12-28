import cors from "cors";
import express from "express";
import helmet from "helmet";
import type { AppConfig } from "./config.js";
import { createHealthRouter } from "./routes/health.js";

export function createApp(config: AppConfig) {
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

  // Explicit 404 for unimplemented/unknown routes (no fake responses).
  app.use((_req, res) => {
    res.status(404).json({ error: "not_found" });
  });

  return app;
}
