import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  PRESENCE_STALE_THRESHOLD_MS,
  computeLiveTeamCounts,
  deliverActivationToMember,
  effectivePresenceState,
  type MemberPresenceDoc,
} from "../dist/services/activationService.js";

describe("Real-Time Presence Logic", () => {
  const nowMs = Date.parse("2026-12-28T18:00:00.000Z");
  const freshIso = new Date(nowMs - 15_000).toISOString();
  const staleIso = new Date(nowMs - PRESENCE_STALE_THRESHOLD_MS - 5_000).toISOString();

  it("never marks a member as working without an explicit activeTaskId", () => {
    const doc: MemberPresenceDoc = {
      uid: "u1",
      state: "working",
      lastActiveAt: freshIso,
      updatedAt: freshIso,
    };
    assert.equal(effectivePresenceState(doc, nowMs), "online");

    const workingDoc: MemberPresenceDoc = {
      ...doc,
      activeTaskId: "task-42",
      activeTaskTitle: "Edit Basirhat Biryani Vlog",
    };
    assert.equal(effectivePresenceState(workingDoc, nowMs), "working");
  });

  it("treats stale and future-dated heartbeats as offline honestly", () => {
    const stale: MemberPresenceDoc = {
      uid: "u1",
      state: "online",
      lastActiveAt: staleIso,
      updatedAt: staleIso,
    };
    assert.equal(effectivePresenceState(stale, nowMs), "offline");

    const futureIso = "2099-12-31T23:59:59.000Z";
    const spoofed: MemberPresenceDoc = {
      uid: "u1",
      state: "online",
      lastActiveAt: futureIso,
      updatedAt: futureIso,
    };
    assert.equal(effectivePresenceState(spoofed, nowMs), "offline");

    const tsDoc: MemberPresenceDoc = {
      uid: "u2",
      state: "online",
      lastActiveAt: { toMillis: () => nowMs - 5_000 },
      updatedAt: { toDate: () => new Date(nowMs - 5_000) },
    };
    assert.equal(effectivePresenceState(tsDoc, nowMs), "online");
  });

  it("computes real counts without dummy data", () => {
    const presences = new Map<string, MemberPresenceDoc>([
      ["u1", { uid: "u1", state: "working", activeTaskId: "t1", lastActiveAt: freshIso, updatedAt: freshIso }],
      ["u2", { uid: "u2", state: "online", lastActiveAt: freshIso, updatedAt: freshIso }],
      ["u3", { uid: "u3", state: "online", lastActiveAt: staleIso, updatedAt: staleIso }],
    ]);

    const counts = computeLiveTeamCounts({
      activeMemberUids: ["u1", "u2", "u3", "u4"],
      presencesByUid: presences,
      checkedInUidsToday: new Set(["u1", "u2"]),
      nowMs,
    });

    assert.equal(counts.totalMembers, 4);
    assert.equal(counts.activeNow, 2);
    assert.equal(counts.workingNow, 1);
    assert.equal(counts.offline, 2);
    assert.equal(counts.checkedInToday, 2);
  });
});

describe("Activation Alert FCM Delivery", () => {
  it("reports no_token honestly when member has no registered FCM token", async () => {
    const r = await deliverActivationToMember({
      uid: "u1",
      tokens: [],
      title: "Shoot Call",
      body: "Join Haroa shoot",
      alertId: "a1",
      deepLink: "youtubersathi://team/activation/a1",
      nowIso: "2026-12-28T18:00:00.000Z",
      push: { async sendToTokens() { return { ok: true }; } },
    });
    assert.equal(r.deliveryStatus, "no_token");
    assert.equal(r.response, "pending");
  });

  it("reports sent and failed statuses accurately", async () => {
    const sent = await deliverActivationToMember({
      uid: "u1",
      tokens: ["valid-token-123456"],
      title: "Shoot Call",
      body: "Join Rajarhat shoot",
      alertId: "a1",
      deepLink: "youtubersathi://team/activation/a1",
      nowIso: "2026-12-28T18:00:00.000Z",
      push: { async sendToTokens() { return { ok: true }; } },
    });
    assert.equal(sent.deliveryStatus, "sent");

    const failed = await deliverActivationToMember({
      uid: "u2",
      tokens: ["expired-token-123456"],
      title: "Shoot Call",
      body: "Join Rajarhat shoot",
      alertId: "a1",
      deepLink: "youtubersathi://team/activation/a1",
      nowIso: "2026-12-28T18:00:00.000Z",
      push: { async sendToTokens() { return { ok: false, error: "registration-token-not-registered" }; } },
    });
    assert.equal(failed.deliveryStatus, "failed");
    assert.match(failed.deliveryError ?? "", /not-registered/);
  });
});
