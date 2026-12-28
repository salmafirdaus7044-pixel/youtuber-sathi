import assert from "node:assert/strict";
import { describe, it } from "node:test";
import {
  USER_ROLES,
  hasPermission,
  isSuperAdmin,
  isValidRole,
} from "../dist/types/domain.js";
import { loadConfig } from "../dist/config.js";

describe("RBAC permissions", () => {
  it("grants owner all super admin permissions", () => {
    assert.equal(isSuperAdmin("owner"), true);
    assert.equal(hasPermission("owner", "manage_team_roles"), true);
    assert.equal(hasPermission("owner", "manage_invites"), true);
    assert.equal(hasPermission("owner", "manage_app_settings"), true);
    assert.equal(hasPermission("owner", "connect_youtube_oauth"), true);
    assert.equal(
      hasPermission("owner", "view_private_youtube_analytics"),
      true
    );
  });

  it("blocks every non-owner role from super admin functions", () => {
    for (const role of USER_ROLES.filter((r) => r !== "owner")) {
      assert.equal(isSuperAdmin(role), false);
      assert.equal(hasPermission(role, "manage_team_roles"), false);
      assert.equal(hasPermission(role, "manage_invites"), false);
      assert.equal(hasPermission(role, "manage_app_settings"), false);
      assert.equal(hasPermission(role, "connect_youtube_oauth"), false);
      assert.equal(
        hasPermission(role, "view_private_youtube_analytics"),
        false
      );
    }
  });

  it("allows admins to moderate chat and post announcements without owner rights", () => {
    assert.equal(hasPermission("admin", "post_announcement"), true);
    assert.equal(hasPermission("admin", "moderate_chat"), true);
    assert.equal(hasPermission("admin", "manage_all_tasks"), true);
    assert.equal(hasPermission("member", "moderate_chat"), false);
    assert.equal(hasPermission("member", "post_announcement"), false);
  });

  it("allows ordinary members to collaborate without admin privileges", () => {
    assert.equal(hasPermission("member", "send_chat_message"), true);
    assert.equal(hasPermission("member", "vote_poll"), true);
    assert.equal(hasPermission("member", "update_assigned_task"), true);
    assert.equal(hasPermission("member", "view_trends"), true);
    assert.equal(hasPermission("member", "view_places"), true);
    assert.equal(hasPermission("member", "view_public_youtube_stats"), true);
    assert.equal(hasPermission("member", "create_content_idea"), true);
  });

  it("validates allowed role strings strictly", () => {
    assert.equal(isValidRole("owner"), true);
    assert.equal(isValidRole("researcher"), true);
    assert.equal(isValidRole("superadmin"), false);
    assert.equal(isValidRole(null), false);
  });
});

describe("Config loader", () => {
  it("reports integrations unavailable honestly when API secrets are missing", () => {
    const cfg = loadConfig({ PORT: "8080" });
    assert.equal(cfg.capabilities.placesConfigured, false);
    assert.equal(cfg.capabilities.youtubeApiConfigured, false);
    assert.equal(cfg.capabilities.youtubeOAuthConfigured, false);
    assert.equal(cfg.capabilities.geminiConfigured, false);
  });

  it("rejects invalid port values", () => {
    assert.throws(() => loadConfig({ PORT: "not-a-port" }));
    assert.throws(() => loadConfig({ PORT: "99999" }));
  });
});
