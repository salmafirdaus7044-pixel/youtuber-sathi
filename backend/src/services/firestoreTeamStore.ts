import type { Firestore } from "firebase-admin/firestore";
import type {
  AuditLogInput,
  OwnershipSettingsRecord,
  TeamInviteRecord,
  TeamMemberRecord,
  TeamStore,
} from "../services/authService.js";
import type { PrincipalLookup } from "../middleware/auth.js";
import type { AuthenticatedPrincipal } from "../types/domain.js";

export class FirestoreTeamStore implements TeamStore, PrincipalLookup {
  constructor(private readonly db: Firestore) {}

  async findByUid(uid: string): Promise<AuthenticatedPrincipal | null> {
    const member = await this.getMember(uid);
    if (!member) return null;
    return {
      uid: member.uid,
      email: member.email,
      role: member.role,
      active: member.active,
    };
  }

  async getMember(uid: string): Promise<TeamMemberRecord | null> {
    const snap = await this.db.collection("users").doc(uid).get();
    return snap.exists ? (snap.data() as TeamMemberRecord) : null;
  }

  async listMembers(): Promise<TeamMemberRecord[]> {
    const snap = await this.db.collection("users").orderBy("joinedAt", "asc").limit(200).get();
    return snap.docs.map((d) => d.data() as TeamMemberRecord);
  }

  async getInvite(normalizedEmail: string): Promise<TeamInviteRecord | null> {
    const snap = await this.db.collection("invites").doc(normalizedEmail).get();
    return snap.exists ? (snap.data() as TeamInviteRecord) : null;
  }

  async listInvites(): Promise<TeamInviteRecord[]> {
    const snap = await this.db.collection("invites").orderBy("createdAt", "desc").limit(200).get();
    return snap.docs.map((d) => d.data() as TeamInviteRecord);
  }

  async getOwnership(): Promise<OwnershipSettingsRecord | null> {
    const snap = await this.db.collection("settings").doc("ownership").get();
    return snap.exists ? (snap.data() as OwnershipSettingsRecord) : null;
  }

  async bootstrapOwner(
    member: TeamMemberRecord,
    ownership: OwnershipSettingsRecord,
    audit: AuditLogInput
  ): Promise<void> {
    await this.db.runTransaction(async (tx) => {
      const ownershipRef = this.db.collection("settings").doc("ownership");
      const existing = await tx.get(ownershipRef);
      if (existing.exists) {
        throw new Error("Ownership already initialized");
      }
      tx.set(this.db.collection("users").doc(member.uid), member);
      tx.set(ownershipRef, ownership);
      const logRef = this.db.collection("audit_logs").doc();
      tx.set(logRef, { id: logRef.id, ...audit });
    });
  }

  async acceptInvite(
    member: TeamMemberRecord,
    normalizedEmail: string,
    audit: AuditLogInput
  ): Promise<void> {
    await this.db.runTransaction(async (tx) => {
      const inviteRef = this.db.collection("invites").doc(normalizedEmail);
      const inviteSnap = await tx.get(inviteRef);
      if (!inviteSnap.exists || inviteSnap.data()?.status !== "pending") {
        throw new Error("Invite no longer pending");
      }
      tx.set(this.db.collection("users").doc(member.uid), member);
      tx.update(inviteRef, { status: "accepted" });
      const logRef = this.db.collection("audit_logs").doc();
      tx.set(logRef, { id: logRef.id, ...audit });
    });
  }

  async saveInvite(invite: TeamInviteRecord, audit: AuditLogInput): Promise<void> {
    const batch = this.db.batch();
    batch.set(this.db.collection("invites").doc(invite.email), invite);
    const logRef = this.db.collection("audit_logs").doc();
    batch.set(logRef, { id: logRef.id, ...audit });
    await batch.commit();
  }

  async updateMember(
    uid: string,
    patch: Partial<Pick<TeamMemberRecord, "role" | "active" | "updatedAt">>,
    audit: AuditLogInput
  ): Promise<TeamMemberRecord> {
    return this.db.runTransaction(async (tx) => {
      const ref = this.db.collection("users").doc(uid);
      const snap = await tx.get(ref);
      if (!snap.exists) throw new Error("Member not found");
      const updated = { ...(snap.data() as TeamMemberRecord), ...patch };
      tx.update(ref, patch);
      const logRef = this.db.collection("audit_logs").doc();
      tx.set(logRef, { id: logRef.id, ...audit });
      return updated;
    });
  }

  async transferOwnershipTx(
    oldOwnerUid: string,
    newOwnerUid: string,
    newOwnerEmail: string,
    nowIso: string,
    audit: AuditLogInput
  ): Promise<{ previousOwner: TeamMemberRecord; newOwner: TeamMemberRecord }> {
    return this.db.runTransaction(async (tx) => {
      const oldRef = this.db.collection("users").doc(oldOwnerUid);
      const newRef = this.db.collection("users").doc(newOwnerUid);
      const ownershipRef = this.db.collection("settings").doc("ownership");

      const [oldSnap, newSnap] = await Promise.all([tx.get(oldRef), tx.get(newRef)]);
      if (!oldSnap.exists || oldSnap.data()?.role !== "owner") {
        throw new Error("Caller is not current owner");
      }
      if (!newSnap.exists || !newSnap.data()?.active) {
        throw new Error("Target owner is not active");
      }

      const previousOwner: TeamMemberRecord = {
        ...(oldSnap.data() as TeamMemberRecord),
        role: "admin",
        updatedAt: nowIso,
      };
      const newOwner: TeamMemberRecord = {
        ...(newSnap.data() as TeamMemberRecord),
        role: "owner",
        updatedAt: nowIso,
      };

      tx.update(oldRef, { role: "admin", updatedAt: nowIso });
      tx.update(newRef, { role: "owner", updatedAt: nowIso });
      tx.set(ownershipRef, {
        ownerUid: newOwnerUid,
        ownerEmail: newOwnerEmail,
        updatedAt: nowIso,
        updatedBy: oldOwnerUid,
      });
      const logRef = this.db.collection("audit_logs").doc();
      tx.set(logRef, { id: logRef.id, ...audit });

      return { previousOwner, newOwner };
    });
  }
}
