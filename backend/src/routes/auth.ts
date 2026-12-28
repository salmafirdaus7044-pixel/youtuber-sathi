import { Router } from "express";
import { getAuth } from "firebase-admin/auth";
import {
  type AuthService,
  DomainError,
} from "../services/authService.js";
import { USER_ROLES, PERMISSIONS, hasPermission } from "../types/domain.js";

export function createAuthRouter(authService: AuthService): Router {
  const router = Router();

  router.get("/api/v1/auth/me", async (req, res) => {
    const header = req.header("authorization") ?? "";
    const match = header.match(/^Bearer\s+(.+)$/i);
    const idToken = match?.[1]?.trim();

    if (!idToken) {
      res.status(401).json({ error: "missing_bearer_token" });
      return;
    }

    try {
      const decoded = await getAuth().verifyIdToken(idToken, true);
      const member = await authService.resolveOrProvisionMember({
        uid: decoded.uid,
        email: decoded.email ?? "",
        emailVerified: Boolean(decoded.email_verified),
        displayName: decoded.name,
        photoUrl: decoded.picture,
      });

      const permissions = PERMISSIONS.filter((p) => hasPermission(member.role, p));
      res.json({
        member,
        permissions,
        availableRoles: USER_ROLES,
      });
    } catch (err) {
      if (err instanceof DomainError) {
        res.status(err.status).json({ error: err.code, message: err.message });
        return;
      }
      res.status(401).json({ error: "invalid_or_expired_token" });
    }
  });

  return router;
}
