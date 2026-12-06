export type ProjectStatus = 'PLANNED' | 'ACTIVE' | 'ON_HOLD' | 'COMPLETED' | 'ARCHIVED';

export interface Project {
  readonly id: number;
  readonly name: string;
  readonly key: string;
  readonly description: string | null;
  readonly status: ProjectStatus;
  /** ISO date (yyyy-MM-dd) */
  readonly startDate: string | null;
  readonly endDate: string | null;
  readonly teamId: number;
  readonly teamName: string;
  readonly planningId: number;
  /** Whether the current user may edit or delete it (decided by the server). */
  readonly canManage: boolean;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface ProjectRequest {
  readonly name: string;
  readonly key: string;
  readonly description: string | null;
  readonly status: ProjectStatus;
  readonly startDate: string | null;
  readonly endDate: string | null;
  readonly teamId: number;
}

export interface ProjectStats {
  readonly total: number;
  readonly byStatus: Record<ProjectStatus, number>;
}

export interface ProjectFilter {
  readonly status?: ProjectStatus | null;
  readonly search?: string | null;
}

export const PROJECT_STATUSES: readonly { value: ProjectStatus; label: string; icon: string }[] = [
  { value: 'PLANNED', label: 'Planned', icon: 'event_note' },
  { value: 'ACTIVE', label: 'Active', icon: 'play_circle' },
  { value: 'ON_HOLD', label: 'On hold', icon: 'pause_circle' },
  { value: 'COMPLETED', label: 'Completed', icon: 'check_circle' },
  { value: 'ARCHIVED', label: 'Archived', icon: 'inventory_2' },
];

export function statusLabel(status: ProjectStatus): string {
  return PROJECT_STATUSES.find((s) => s.value === status)?.label ?? status;
}

/** Same rules as the backend (Project.java). */
export const PROJECT_KEY_PATTERN = /^[A-Za-z][A-Za-z0-9]{1,9}$/;
export const PROJECT_NAME_MIN = 3;
export const PROJECT_NAME_MAX = 120;
export const PROJECT_DESCRIPTION_MAX = 2000;
