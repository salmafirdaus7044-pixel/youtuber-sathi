export const USER_ROLES = [
  "owner",
  "admin",
  "editor",
  "videographer",
  "researcher",
  "member",
] as const;

export type UserRole = (typeof USER_ROLES)[number];

export const PERMISSIONS = [
  "manage_team_roles",
  "manage_invites",
  "manage_app_settings",
  "connect_youtube_oauth",
  "view_private_youtube_analytics",
  "post_announcement",
  "moderate_chat",
  "create_poll",
  "record_decision",
  "manage_all_tasks",
  "update_assigned_task",
  "send_chat_message",
  "vote_poll",
  "view_trends",
  "view_places",
  "view_public_youtube_stats",
  "create_content_idea",
] as const;

export type Permission = (typeof PERMISSIONS)[number];

const ROLE_PERMISSION_MAP: Record<UserRole, ReadonlySet<Permission>> = {
  owner: new Set<Permission>(PERMISSIONS),
  admin: new Set<Permission>([
    "post_announcement",
    "moderate_chat",
    "create_poll",
    "record_decision",
    "manage_all_tasks",
    "update_assigned_task",
    "send_chat_message",
    "vote_poll",
    "view_trends",
    "view_places",
    "view_public_youtube_stats",
    "create_content_idea",
  ]),
  editor: new Set<Permission>([
    "update_assigned_task",
    "send_chat_message",
    "vote_poll",
    "view_trends",
    "view_places",
    "view_public_youtube_stats",
    "create_content_idea",
  ]),
  videographer: new Set<Permission>([
    "update_assigned_task",
    "send_chat_message",
    "vote_poll",
    "view_trends",
    "view_places",
    "view_public_youtube_stats",
    "create_content_idea",
  ]),
  researcher: new Set<Permission>([
    "update_assigned_task",
    "send_chat_message",
    "vote_poll",
    "view_trends",
    "view_places",
    "view_public_youtube_stats",
    "create_content_idea",
  ]),
  member: new Set<Permission>([
    "update_assigned_task",
    "send_chat_message",
    "vote_poll",
    "view_trends",
    "view_places",
    "view_public_youtube_stats",
    "create_content_idea",
  ]),
};

export function isValidRole(value: unknown): value is UserRole {
  return (
    typeof value === "string" &&
    (USER_ROLES as readonly string[]).includes(value)
  );
}

export function hasPermission(role: UserRole, permission: Permission): boolean {
  return ROLE_PERMISSION_MAP[role].has(permission);
}

export function isSuperAdmin(role: UserRole): boolean {
  return role === "owner";
}

export interface AuthenticatedPrincipal {
  uid: string;
  email: string;
  role: UserRole;
  active: boolean;
}
