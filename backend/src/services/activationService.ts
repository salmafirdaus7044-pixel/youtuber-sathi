export type PresenceState = "online" | "working" | "offline";

export interface TimestampLike {
  toDate?(): Date;
  toMillis?(): number;
}

export interface MemberPresenceDoc {
  uid: string;
  state: PresenceState;
  activeTaskId?: string;
  activeTaskTitle?: string;
  lastActiveAt: string | TimestampLike;
  updatedAt: string | TimestampLike;
}

export interface LiveTeamCounts {
  totalMembers: number;
  activeNow: number;
  workingNow: number;
  offline: number;
  checkedInToday: number;
  presenceStaleThresholdSeconds: number;
  computedAt: string;
}

export const PRESENCE_STALE_THRESHOLD_MS = 90_000; // 90s heartbeat freshness window

function toEpochMs(value: string | TimestampLike): number {
  if (typeof value === "string") return Date.parse(value);
  if (value && typeof value.toMillis === "function") return value.toMillis();
  if (value && typeof value.toDate === "function") return value.toDate().getTime();
  return Number.NaN;
}

export function effectivePresenceState(
  presence: MemberPresenceDoc | null | undefined,
  nowMs: number
): PresenceState {
  if (!presence) return "offline";
  if (presence.state === "offline") return "offline";
  const lastMs = toEpochMs(presence.lastActiveAt);
  if (
    !Number.isFinite(lastMs) ||
    nowMs - lastMs > PRESENCE_STALE_THRESHOLD_MS ||
    lastMs - nowMs > 60_000
  ) {
    return "offline";
  }
  // Never treat a member as "working" unless an explicit activeTaskId is attached.
  if (presence.state === "working" && presence.activeTaskId?.trim()) {
    return "working";
  }
  return "online";
}

export function computeLiveTeamCounts(input: {
  activeMemberUids: string[];
  presencesByUid: Map<string, MemberPresenceDoc>;
  checkedInUidsToday: Set<string>;
  nowMs?: number;
}): LiveTeamCounts {
  const nowMs = input.nowMs ?? Date.now();
  const uniqueMembers = new Set(input.activeMemberUids);
  let activeNow = 0;
  let workingNow = 0;

  for (const uid of uniqueMembers) {
    const state = effectivePresenceState(input.presencesByUid.get(uid), nowMs);
    if (state === "online") {
      activeNow += 1;
    } else if (state === "working") {
      activeNow += 1;
      workingNow += 1;
    }
  }

  let checkedInToday = 0;
  for (const uid of uniqueMembers) {
    if (input.checkedInUidsToday.has(uid)) checkedInToday += 1;
  }

  const totalMembers = uniqueMembers.size;
  return {
    totalMembers,
    activeNow,
    workingNow,
    offline: Math.max(0, totalMembers - activeNow),
    checkedInToday,
    presenceStaleThresholdSeconds: Math.floor(PRESENCE_STALE_THRESHOLD_MS / 1000),
    computedAt: new Date(nowMs).toISOString(),
  };
}

export type DeliveryStatus = "queued" | "sent" | "failed" | "no_token";

export interface ActivationAlertReceipt {
  uid: string;
  deliveryStatus: DeliveryStatus;
  deliveryError?: string;
  response: "pending" | "active_now" | "on_the_way" | "unavailable";
  updatedAt: string;
}

export interface ActivationPushAdapter {
  sendToTokens(input: {
    tokens: string[];
    title: string;
    body: string;
    alertId: string;
    deepLink: string;
  }): Promise<{ ok: boolean; error?: string }>;
}

export async function deliverActivationToMember(input: {
  uid: string;
  tokens: string[];
  title: string;
  body: string;
  alertId: string;
  deepLink: string;
  nowIso: string;
  push: ActivationPushAdapter;
}): Promise<ActivationAlertReceipt> {
  const cleanTokens = input.tokens.filter((t) => typeof t === "string" && t.length >= 10);
  if (cleanTokens.length === 0) {
    return {
      uid: input.uid,
      deliveryStatus: "no_token",
      deliveryError: "No registered FCM device token for this member.",
      response: "pending",
      updatedAt: input.nowIso,
    };
  }

  try {
    const res = await input.push.sendToTokens({
      tokens: cleanTokens,
      title: input.title,
      body: input.body,
      alertId: input.alertId,
      deepLink: input.deepLink,
    });
    if (res.ok) {
      return {
        uid: input.uid,
        deliveryStatus: "sent",
        response: "pending",
        updatedAt: input.nowIso,
      };
    }
    return {
      uid: input.uid,
      deliveryStatus: "failed",
      deliveryError: (res.error ?? "FCM delivery failed.").slice(0, 300),
      response: "pending",
      updatedAt: input.nowIso,
    };
  } catch (err) {
    return {
      uid: input.uid,
      deliveryStatus: "failed",
      deliveryError: (err instanceof Error ? err.message : "Unexpected FCM error").slice(0, 300),
      response: "pending",
      updatedAt: input.nowIso,
    };
  }
}
