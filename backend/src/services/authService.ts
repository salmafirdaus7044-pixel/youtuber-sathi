import {
  type AuthenticatedPrincipal,
  type UserRole,
  isValidRole,
} from "../types/domain.js";

export interface TeamMemberRecord extends AuthenticatedPrincipal {
  displayName: string;
  photoUrl: string;
  joinedAt: string;
  updatedAt: string;
}

export interface TeamInviteRecord {
  email: string;
  role: Exclude<UserRole, "owner">;
  invitedBy: string;
  status: "pending" | "accepted" | "revoked";
  createdAt: string;
}

export interface OwnershipSettingsRecord {
  ownerUid: string;
  ownerEmail: string;
  updatedAt: string;
  updatedBy: string;
}

export interface AuditLogInput {
  actorUid: string;
  action: string;
  targetPath: string;
  createdAt: string;
}

export interface VerifiedTokenInfo {
  uid: string;
  email: string;
  emailVerified: boolean;
  displayName?: string;
  photoUrl?: string;
}

export interface TeamStore {
  getMember(uid: string): Promise<TeamMemberRecord | null>;
  listMembers(): Promise<TeamMemberRecord[]>;
  getInvite(normalizedEmail: string): Promise<TeamInviteRecord | null>;
  listInvites(): Promise<TeamInviteRecord[]>;
  getOwnership(): Promise<OwnershipSettingsRecord | null>;
  bootstrapOwner(
    member: TeamMemberRecord,
    ownership: OwnershipSettingsRecord,
    audit: AuditLogInput
  ): Promise<void>;
  acceptInvite(
    member: TeamMemberRecord,
    normalizedEmail: string,
    audit: AuditLogInput
  ): Promise<void>;
  saveInvite(invite: TeamInviteRecord, audit: AuditLogInput): Promise<void>;
  updateMember(
    uid: string,
    patch: Partial<Pick<TeamMemberRecord, "role" | "active" | "updatedAt">>,
    audit: AuditLogInput
  ): Promise<TeamMemberRecord>;
  transferOwnershipTx(
    oldOwnerUid: string,
    newOwnerUid: string,
    newOwnerEmail: string,
    nowIso: string,
    audit: AuditLogInput
  ): Promise<{ previousOwner: TeamMemberRecord; newOwner: TeamMemberRecord }>;
}

export type AuthErrorCode =
  | "email_not_verified"
  | "account_deactivated"
  | "not_invited"
  | "forbidden"
  | "invalid_role"
  | "cannot_invite_owner"
  | "cannot_assign_owner_directly"
  | "cannot_demote_or_deactivate_owner"
  | "member_not_found"
  | "invalid_confirmation"
  | "same_owner";

export class DomainError extends Error {
  readonly code: AuthErrorCode;
  readonly status: number;

  constructor(code: AuthErrorCode, status: number, message: string) {
    super(message);
    this.name = "DomainError";
    this.code = code;
    this.status = status;
  }
}

export const OWNERSHIP_TRANSFER_CONFIRMATION = "TRANSFER_OWNERSHIP";

export function normalizeEmail(email: string): string {
  return email.trim().toLowerCase();
}

export class AuthService {
  private readonly store: TeamStore;
  private readonly bootstrapOwnerEmail: string;
  private readonly now: () => Date;

  constructor(
    store: TeamStore,
    bootstrapOwnerEmail: string,
    now: () => Date = () => new Date()
  ) {
    this.store = store;
    this.bootstrapOwnerEmail = bootstrapOwnerEmail;
    this.now = now;
  }

  async resolveOrProvisionMember(
    token: VerifiedTokenInfo
  ): Promise<TeamMemberRecord> {
    if (!token.emailVerified || !token.email.trim()) {
      throw new DomainError(
        "email_not_verified",
        403,
        "A verified Google email address is required."
      );
    }

    const email = normalizeEmail(token.email);
    const existing = await this.store.getMember(token.uid);
    if (existing) {
      if (!existing.active) {
        throw new DomainError(
          "account_deactivated",
          403,
          "Your team access has been deactivated by the Owner."
        );
      }
      return existing;
    }

    const nowIso = this.now().toISOString();
    const ownership = await this.store.getOwnership();

    // First-time bootstrap: only if no owner has been bound yet AND email matches configured bootstrap owner.
    if (
      !ownership &&
      this.bootstrapOwnerEmail &&
      email === normalizeEmail(this.bootstrapOwnerEmail)
    ) {
      const ownerRecord: TeamMemberRecord = {
        uid: token.uid,
        email,
        displayName: token.displayName?.trim() || "Owner",
        photoUrl: token.photoUrl ?? "",
        role: "owner",
        active: true,
        joinedAt: nowIso,
        updatedAt: nowIso,
      };
      await this.store.bootstrapOwner(
        ownerRecord,
        {
          ownerUid: token.uid,
          ownerEmail: email,
          updatedAt: nowIso,
          updatedBy: token.uid,
        },
        {
          actorUid: token.uid,
          action: "bootstrap_owner",
          targetPath: `users/${token.uid}`,
          createdAt: nowIso,
        }
      );
      return ownerRecord;
    }

    // Otherwise require an explicit pending Owner invite.
    const invite = await this.store.getInvite(email);
    if (!invite || invite.status !== "pending") {
      throw new DomainError(
        "not_invited",
        403,
        "Access is private. Ask the Owner of The Umami Ledger to invite your email."
      );
    }

    const memberRecord: TeamMemberRecord = {
      uid: token.uid,
      email,
      displayName: token.displayName?.trim() || email.split("@")[0] || "Member",
      photoUrl: token.photoUrl?.startsWith("https://") ? token.photoUrl : "",
      role: invite.role,
      active: true,
      joinedAt: nowIso,
      updatedAt: nowIso,
    };
    await this.store.acceptInvite(memberRecord, email, {
      actorUid: token.uid,
      action: "accept_invite",
      targetPath: `users/${token.uid}`,
      createdAt: nowIso,
    });
    return memberRecord;
  }

  async inviteMember(
    actor: AuthenticatedPrincipal,
    rawEmail: string,
    role: string
  ): Promise<TeamInviteRecord> {
    if (actor.role !== "owner") {
      throw new DomainError("forbidden", 403, "Only the Owner can invite members.");
    }
    if (role === "owner") {
      throw new DomainError(
        "cannot_invite_owner",
        400,
        "Cannot invite another account directly as owner. Use ownership transfer instead."
      );
    }
    if (!isValidRole(role)) {
      throw new DomainError("invalid_role", 400, "Invalid team role.");
    }

    const email = normalizeEmail(rawEmail);
    const nowIso = this.now().toISOString();
    const inviteRole = role as Exclude<UserRole, "owner">;
    const invite: TeamInviteRecord = {
      email,
      role: inviteRole,
      invitedBy: actor.uid,
      status: "pending",
      createdAt: nowIso,
    };
    await this.store.saveInvite(invite, {
      actorUid: actor.uid,
      action: "invite_member",
      targetPath: `invites/${email}`,
      createdAt: nowIso,
    });
    return invite;
  }

  async updateMemberRole(
    actor: AuthenticatedPrincipal,
    targetUid: string,
    patch: { role?: string; active?: boolean }
  ): Promise<TeamMemberRecord> {
    if (actor.role !== "owner") {
      throw new DomainError(
        "forbidden",
        403,
        "Only the Owner can modify team roles or access."
      );
    }

    const target = await this.store.getMember(targetUid);
    if (!target) {
      throw new DomainError("member_not_found", 404, "Team member not found.");
    }

    if (patch.role === "owner") {
      throw new DomainError(
        "cannot_assign_owner_directly",
        400,
        "Use the explicit ownership transfer endpoint to assign a new Owner."
      );
    }

    if (patch.role !== undefined && !isValidRole(patch.role)) {
      throw new DomainError("invalid_role", 400, "Invalid team role.");
    }

    if (
      target.role === "owner" &&
      ((patch.role !== undefined && patch.role !== "owner") ||
        patch.active === false)
    ) {
      throw new DomainError(
        "cannot_demote_or_deactivate_owner",
        409,
        "Transfer ownership before changing or deactivating the current Owner account."
      );
    }

    const nowIso = this.now().toISOString();
    const updated = await this.store.updateMember(
      targetUid,
      {
        ...(patch.role !== undefined ? { role: patch.role as UserRole } : {}),
        ...(patch.active !== undefined ? { active: patch.active } : {}),
        updatedAt: nowIso,
      },
      {
        actorUid: actor.uid,
        action: "update_member_access",
        targetPath: `users/${targetUid}`,
        createdAt: nowIso,
      }
    );
    return updated;
  }

  async transferOwnership(
    actor: AuthenticatedPrincipal,
    newOwnerUid: string,
    confirmation: string
  ): Promise<{ previousOwner: TeamMemberRecord; newOwner: TeamMemberRecord }> {
    if (actor.role !== "owner") {
      throw new DomainError(
        "forbidden",
        403,
        "Only the current Owner can transfer ownership."
      );
    }
    if (confirmation !== OWNERSHIP_TRANSFER_CONFIRMATION) {
      throw new DomainError(
        "invalid_confirmation",
        400,
        `Confirmation text must equal ${OWNERSHIP_TRANSFER_CONFIRMATION}.`
      );
    }
    if (newOwnerUid === actor.uid) {
      throw new DomainError(
        "same_owner",
        400,
        "Select a different active team member to transfer ownership to."
      );
    }

    const target = await this.store.getMember(newOwnerUid);
    if (!target || !target.active) {
      throw new DomainError(
        "member_not_found",
        404,
        "Target must be an active team member before receiving ownership."
      );
    }

    const nowIso = this.now().toISOString();
    return this.store.transferOwnershipTx(
      actor.uid,
      newOwnerUid,
      target.email,
      nowIso,
      {
        actorUid: actor.uid,
        action: "transfer_ownership",
        targetPath: `settings/ownership`,
        createdAt: nowIso,
      }
    );
  }
}
