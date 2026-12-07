import { SystemRole } from '../users/users.model';

export type ProjectRole = 'PROJECT_MANAGER' | 'PRODUCT_OWNER' | 'TEAM_LEAD' | 'DEVELOPER';

/** Same limit as the backend's Team.MAX_NAME_LENGTH. */
export const TEAM_NAME_MAX = 100;

export const PROJECT_ROLES: readonly { value: ProjectRole; label: string }[] = [
  { value: 'PROJECT_MANAGER', label: 'Project Manager' },
  { value: 'PRODUCT_OWNER', label: 'Product Owner' },
  { value: 'TEAM_LEAD', label: 'Team Lead' },
  { value: 'DEVELOPER', label: 'Developer' },
];

export interface TeamSummary {
  readonly id: number;
  readonly name: string;
  readonly memberCount: number;
  readonly projectManagerId: number | null;
  readonly projectManagerName: string | null;
  readonly productOwnerName: string | null;
  readonly teamLeadName: string | null;
  readonly completeLeadership: boolean;
}

export interface TeamMemberItem {
  readonly id: number;
  readonly userId: number;
  readonly fullName: string;
  readonly email: string;
  readonly systemRole: SystemRole;
  readonly projectRole: ProjectRole;
  readonly active: boolean;
}

export interface TeamDetail {
  readonly id: number;
  readonly name: string;
  readonly members: TeamMemberItem[];
  readonly completeLeadership: boolean;
  readonly missingRequiredRoles: ProjectRole[];
}

export interface MemberCandidate {
  readonly id: number;
  readonly fullName: string;
  readonly email: string;
  readonly role: SystemRole;
}

export interface CreateTeamPayload {
  readonly name: string;
  readonly projectManagerId?: number | null;
}

export interface AddTeamMemberPayload {
  readonly userId: number;
  readonly projectRole: ProjectRole;
}

export function projectRoleLabel(role: ProjectRole): string {
  return PROJECT_ROLES.find((entry) => entry.value === role)?.label ?? role;
}
