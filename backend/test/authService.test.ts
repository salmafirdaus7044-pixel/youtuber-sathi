import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  AuthService,
  DomainError,
  OWNERSHIP_TRANSFER_CONFIRMATION,
  type AuditLogInput,
  type OwnershipSettingsRecord,
  type TeamInviteRecord,
  type TeamMemberRecord,
  type TeamStore,
} from "../dist/services/authService.js";

class InMemoryTeamStore implements TeamStore {
  members = new Map<string, TeamMemberRecord>();
  invites = new Map<string, TeamInviteRecord>();
  ownership: OwnershipSettingsRecord | null = null;
  audits: AuditLogInput[] = [];

  async getMember(uid: string) {
    return this.members.get(uid) ?? null;
  }
  async listMembers() {
    return [...this.members.values()];
  }
  async getInvite(email: string) {
    return this.invites.get(email) ?? null;
  }
  async listInvites() {
    return [...this.invites.values()];
  }
  async getOwnership() {
    return this.ownership;
  }
  async bootstrapOwner(
    member: TeamMemberRecord,
    ownership: OwnershipSettingsRecord,
    audit: AuditLogInput
  ) {
    this.members.set(member.uid, member);
    this.ownership = ownership;
    this.audits.push(audit);
  }
  async acceptInvite(
    member: TeamMemberRecord,
    email: string,
    audit: AuditLogInput
  ) {
    const invite = this.invites.get(email);
    if (invite) invite.status = "accepted";
    this.members.set(member.uid, member);
    this.audits.push(audit);
  }
  async saveInvite(invite: TeamInviteRecord, audit: AuditLogInput) {
    this.invites.set(invite.email, invite);
    this.audits.push(audit);
  }
  async updateMember(
    uid: string,
    patch: Partial<Pick<TeamMemberRecord, "role" | "active" | "updatedAt">>,
    audit: AuditLogInput
  ) {
    const existing = this.members.get(uid)!;
    const updated = { ...existing, ...patch };
    this.members.set(uid, updated);
    this.audits.push(audit);
    return updated;
  }
  async transferOwnershipTx(
    oldOwnerUid: string,
    newOwnerUid: string,
    newOwnerEmail: string,
    nowIso: string,
    audit: AuditLogInput
  ) {
    const oldOwner = {
      ...this.members.get(oldOwnerUid)!,
      role: "admin" as const,
      updatedAt: nowIso,
    };
    const newOwner = {
      ...this.members.get(newOwnerUid)!,
      role: "owner" as const,
      updatedAt: nowIso,
    };
    this.members.set(oldOwnerUid, oldOwner);
    this.members.set(newOwnerUid, newOwner);
    this.ownership = {
      ownerUid: newOwnerUid,
      ownerEmail: newOwnerEmail,
      updatedAt: nowIso,
      updatedBy: oldOwnerUid,
    };
    this.audits.push(audit);
    return { previousOwner: oldOwner, newOwner };
  }
}

describe("AuthService", () => {
  it("bootstraps the verified owner email once and rejects outsiders", async () => {
    const store = new InMemoryTeamStore();
    const svc = new AuthService(store, "owner@example.com");

    const owner = await svc.resolveOrProvisionMember({
      uid: "u-owner",
      email: "OWNER@example.com",
      emailVerified: true,
      displayName: "Channel Owner",
    });
    assert.equal(owner.role, "owner");
    assert.equal(store.ownership?.ownerUid, "u-owner");

    await assert.rejects(
      () =>
        svc.resolveOrProvisionMember({
          uid: "u-stranger",
          email: "stranger@example.com",
          emailVerified: true,
        }),
      (err: unknown) => err instanceof DomainError && err.code === "not_invited"
    );
  });

  it("rejects unverified Google emails", async () => {
    const svc = new AuthService(new InMemoryTeamStore(), "owner@example.com");
    await assert.rejects(
      () =>
        svc.resolveOrProvisionMember({
          uid: "u-owner",
          email: "owner@example.com",
          emailVerified: false,
        }),
      (err: unknown) =>
        err instanceof DomainError && err.code === "email_not_verified"
    );
  });

  it("allows owner to invite a member, blocks inviting as owner, and blocks non-owner invites", async () => {
    const store = new InMemoryTeamStore();
    const svc = new AuthService(store, "owner@example.com");
    const owner = await svc.resolveOrProvisionMember({
      uid: "u-owner",
      email: "owner@example.com",
      emailVerified: true,
    });

    await assert.rejects(
      () => svc.inviteMember(owner, "x@example.com", "owner"),
      (err: unknown) =>
        err instanceof DomainError && err.code === "cannot_invite_owner"
    );

    await svc.inviteMember(owner, "Editor@Example.com", "editor");
    const editor = await svc.resolveOrProvisionMember({
      uid: "u-editor",
      email: "editor@example.com",
      emailVerified: true,
    });
    assert.equal(editor.role, "editor");
    assert.equal(store.invites.get("editor@example.com")?.status, "accepted");

    await assert.rejects(
      () => svc.inviteMember(editor, "friend@example.com", "member"),
      (err: unknown) => err instanceof DomainError && err.code === "forbidden"
    );
  });

  it("prevents demoting the current owner without explicit ownership transfer", async () => {
    const store = new InMemoryTeamStore();
    const svc = new AuthService(store, "owner@example.com");
    const owner = await svc.resolveOrProvisionMember({
      uid: "u-owner",
      email: "owner@example.com",
      emailVerified: true,
    });

    await assert.rejects(
      () => svc.updateMemberRole(owner, "u-owner", { role: "admin" }),
      (err: unknown) =>
        err instanceof DomainError &&
        err.code === "cannot_demote_or_deactivate_owner"
    );
  });

  it("safely transfers ownership to an active verified team member", async () => {
    const store = new InMemoryTeamStore();
    const svc = new AuthService(store, "owner@example.com");
    const owner = await svc.resolveOrProvisionMember({
      uid: "u-owner",
      email: "owner@example.com",
      emailVerified: true,
    });
    await svc.inviteMember(owner, "nextowner@example.com", "admin");
    const next = await svc.resolveOrProvisionMember({
      uid: "u-next",
      email: "nextowner@example.com",
      emailVerified: true,
    });

    await assert.rejects(
      () => svc.transferOwnership(owner, next.uid, "WRONG"),
      (err: unknown) =>
        err instanceof DomainError && err.code === "invalid_confirmation"
    );

    const result = await svc.transferOwnership(
      owner,
      next.uid,
      OWNERSHIP_TRANSFER_CONFIRMATION
    );
    assert.equal(result.previousOwner.role, "admin");
    assert.equal(result.newOwner.role, "owner");
    assert.equal(store.ownership?.ownerUid, "u-next");
    assert.equal(store.ownership?.ownerEmail, "nextowner@example.com");
  });
});
