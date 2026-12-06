/** Role of a user within a team (US-04), as the API names it. */
export type ProjectRole = 'PROJECT_MANAGER' | 'PRODUCT_OWNER' | 'TEAM_LEAD' | 'DEVELOPER';

/** What the signed-in user holds: the system role from the token, the project roles from their teams. */
export interface Access {
  readonly admin: boolean;
  readonly projectRoles: readonly ProjectRole[];
}

/** A rule on who may see a menu item or open a route (US-06). The server keeps its own checks. */
export type AccessRule = (access: Access) => boolean;

export const anyUser: AccessRule = () => true;

export const adminOnly: AccessRule = (access) => access.admin;

/** The teams list is for those who manage teams: an administrator or a project manager. */
export const teamManagers: AccessRule = (access) =>
  access.admin || access.projectRoles.includes('PROJECT_MANAGER');
