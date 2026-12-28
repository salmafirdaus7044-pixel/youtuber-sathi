import { Router } from "express";
import { z } from "zod";
import {
  type AuthService,
  DomainError,
  type TeamStore,
} from "../services/authService.js";
import {
  type PrincipalLookup,
  createAuthMiddleware,
  requirePermission,
} from "../middleware/auth.js";

const inviteSchema = z.object({
  email: z.string().email().max(254),
  role: z.enum(["admin", "editor", "videographer", "researcher", "member"]),
});

const rolePatchSchema = z.object({
  role: z.enum(["admin", "editor", "videographer", "researcher", "member"]).optional(),
  active: z.boolean().optional(),
});

const transferSchema = z.object({
  newOwnerUid: z.string().min(1).max(128),
  confirmation: z.string().min(1).max(64),
});

export function createAdminRouter(
  authService: AuthService,
  store: TeamStore & PrincipalLookup
): Router {
  const router = Router();
  const requireAuth = createAuthMiddleware(store);

  router.use("/api/v1/admin", requireAuth);

  router.get(
    "/api/v1/admin/members",
    requirePermission("manage_team_roles"),
    async (_req, res) => {
      const [members, invites, ownership] = await Promise.all([
        store.listMembers(),
        store.listInvites(),
        store.getOwnership(),
      ]);
      res.json({ members, invites, ownership });
    }
  );

  router.post(
    "/api/v1/admin/invites",
    requirePermission("manage_invites"),
    async (req, res) => {
      const parsed = inviteSchema.safeParse(req.body);
      if (!parsed.success) {
        res.status(400).json({ error: "invalid_request", issues: parsed.error.issues });
        return;
      }
      try {
        const invite = await authService.inviteMember(
          req.principal!,
          parsed.data.email,
          parsed.data.role
        );
        res.status(201).json({ invite });
      } catch (err) {
        if (err instanceof DomainError) {
          res.status(err.status).json({ error: err.code, message: err.message });
          return;
        }
        throw err;
      }
    }
  );

  router.patch(
    "/api/v1/admin/members/:uid/role",
    requirePermission("manage_team_roles"),
    async (req, res) => {
      const parsed = rolePatchSchema.safeParse(req.body);
      if (!parsed.success) {
        res.status(400).json({ error: "invalid_request", issues: parsed.error.issues });
        return;
      }
      try {
        const targetUid = String(req.params.uid ?? "");
        const member = await authService.updateMemberRole(
          req.principal!,
          targetUid,
          parsed.data
        );
        res.json({ member });
      } catch (err) {
        if (err instanceof DomainError) {
          res.status(err.status).json({ error: err.code, message: err.message });
          return;
        }
        throw err;
      }
    }
  );

  router.post(
    "/api/v1/admin/transfer-ownership",
    requirePermission("manage_team_roles"),
    async (req, res) => {
      const parsed = transferSchema.safeParse(req.body);
      if (!parsed.success) {
        res.status(400).json({ error: "invalid_request", issues: parsed.error.issues });
        return;
      }
      try {
        const result = await authService.transferOwnership(
          req.principal!,
          parsed.data.newOwnerUid,
          parsed.data.confirmation
        );
        res.json(result);
      } catch (err) {
        if (err instanceof DomainError) {
          res.status(err.status).json({ error: err.code, message: err.message });
          return;
        }
        throw err;
      }
    }
  );

  return router;
}
