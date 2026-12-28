import cors from "cors";
import express from "express";
import helmet from "helmet";
import type { AppConfig } from "./config.js";
import type { PrincipalLookup } from "./middleware/auth.js";
import { createAdminRouter } from "./routes/admin.js";
import { createAuthRouter } from "./routes/auth.js";
import { createHealthRouter } from "./routes/health.js";
import type { AuthService, TeamStore } from "./services/authService.js";

export interface AppDependencies {
  authService: AuthService;
  teamStore: TeamStore & PrincipalLookup;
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

  if (deps) {
    app.use(createAuthRouter(deps.authService));
    app.use(createAdminRouter(deps.authService, deps.teamStore));
  }

  // Explicit 404 for unimplemented/unknown routes (no fake responses).
  app.use((_req, res) => {
    res.status(404).json({ error: "not_found" });
  });

  return app;
}
