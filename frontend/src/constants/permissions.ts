// Client-side permission catalog: a UX guard only, the backend checks every call again.
// Roles and what they allow come from the backend's AdminRole.
export const PERMISSIONS = Object.freeze({
  SELF_PROFILE: 'self.profile',
  TEMPLATES_VIEW: 'templates.view',
  DRAFTS_EDIT: 'drafts.edit',
  DRAFTS_REVIEW: 'drafts.review',
  TEMPLATES_STATUS: 'templates.status',
  ADMIN_USERS: 'admin.users',
});

export type Permission = (typeof PERMISSIONS)[keyof typeof PERMISSIONS];

export const ADMIN_ROLES = ['MAKER', 'CHECKER', 'USER_ADMIN'] as const;
export type AdminRole = (typeof ADMIN_ROLES)[number];

export const ROLE_PERMISSIONS: Readonly<Record<AdminRole, readonly Permission[]>> = Object.freeze({
  // Creates, copies, saves, discards and submits drafts
  MAKER: [PERMISSIONS.SELF_PROFILE, PERMISSIONS.TEMPLATES_VIEW, PERMISSIONS.DRAFTS_EDIT],
  // Approves, rejects and publishes drafts; activates and deactivates versions
  CHECKER: [
    PERMISSIONS.SELF_PROFILE,
    PERMISSIONS.TEMPLATES_VIEW,
    PERMISSIONS.DRAFTS_REVIEW,
    PERMISSIONS.TEMPLATES_STATUS,
  ],
  // Manages admin users; no template actions
  USER_ADMIN: [PERMISSIONS.SELF_PROFILE, PERMISSIONS.ADMIN_USERS],
});

export function permissionsFor(roles: readonly AdminRole[]): Set<Permission> {
  return new Set(roles.flatMap((role) => ROLE_PERMISSIONS[role] ?? []));
}
