import type { Request, Response, NextFunction } from "express";
import { getAuth } from "firebase-admin/auth";
import {
  type AuthenticatedPrincipal,
  type Permission,
  hasPermission,
  isValidRole,
} from "../types/domain.js";

declare global {
  namespace Express {
    interface Request {
      principal?: AuthenticatedPrincipal;
    }
  }
}

export interface PrincipalLookup {
  findByUid(uid: string): Promise<AuthenticatedPrincipal | null>;
}

/**
 * Verifies the Firebase ID Token from Authorization: Bearer <token>
 * and resolves the team member's active RBAC profile from Firestore.
 */
export function createAuthMiddleware(lookup: PrincipalLookup) {
  return async function requireAuth(
    req: Request,
    res: Response,
    next: NextFunction
  ): Promise<void> {
    const header = req.header("authorization") ?? "";
    const match = header.match(/^Bearer\s+(.+)$/i);
    const idToken = match?.[1]?.trim();

    if (!idToken) {
      res.status(401).json({ error: "missing_bearer_token" });
      return;
    }

    try {
      const decoded = await getAuth().verifyIdToken(idToken, true);
      const profile = await lookup.findByUid(decoded.uid);

      if (!profile || !profile.active || !isValidRole(profile.role)) {
        res.status(403).json({ error: "account_not_authorized" });
        return;
      }

      req.principal = profile;
      next();
    } catch {
      res.status(401).json({ error: "invalid_or_expired_token" });
    }
  };
}

export function requirePermission(permission: Permission) {
  return function checkPermission(
    req: Request,
    res: Response,
    next: NextFunction
  ): void {
    const principal = req.principal;
    if (!principal) {
      res.status(401).json({ error: "unauthenticated" });
      return;
    }

    if (!hasPermission(principal.role, permission)) {
      res.status(403).json({
        error: "forbidden",
        requiredPermission: permission,
      });
      return;
    }

    next();
  };
}
