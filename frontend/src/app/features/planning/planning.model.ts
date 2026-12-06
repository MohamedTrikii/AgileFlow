/** Same limits as the backend (US-14, US-15). */
export const NAME_MIN = 3;
export const NAME_MAX = 80;
export const SPRINT_GOAL_MAX = 500;
export const SPRINT_MAX_DAYS = 28;
export const SPRINT_CAPACITY_MIN = 1;
export const SPRINT_CAPACITY_MAX = 999;

export type SprintState = 'PLANNED' | 'ACTIVE' | 'CLOSED';

export const SPRINT_STATE_LABELS: Record<SprintState, string> = {
  PLANNED: 'Planned',
  ACTIVE: 'Active',
  CLOSED: 'Closed',
};

/** A sprint of a release; dates are `yyyy-MM-dd`, both inclusive (US-15). */
export interface Sprint {
  readonly id: number;
  readonly releaseId: number;
  readonly name: string;
  readonly goal: string | null;
  readonly startDate: string;
  readonly endDate: string;
  /** In story points. */
  readonly capacity: number;
  readonly state: SprintState;
}

/** A release of a project's planning, with its sprints by start date; dates are `yyyy-MM-dd`, both inclusive. */
export interface Release {
  readonly id: number;
  readonly name: string;
  readonly startDate: string;
  readonly endDate: string;
  /** Length in whole weeks, rounded up. */
  readonly weeks: number;
  readonly sprints: readonly Sprint[];
}

export interface Planning {
  readonly projectId: number;
  readonly projectKey: string;
  readonly projectName: string;
  /** Whether the caller may create releases and sprints: the team lead or an administrator. */
  readonly canManage: boolean;
  readonly releases: readonly Release[];
}

export interface CreateReleasePayload {
  readonly name: string;
  readonly startDate: string;
  readonly endDate: string;
}

export interface CreateSprintPayload {
  readonly name: string;
  readonly goal: string | null;
  readonly startDate: string;
  readonly endDate: string;
  readonly capacity: number;
}

function byStartDate(a: { startDate: string; id: number }, b: { startDate: string; id: number }) {
  return a.startDate.localeCompare(b.startDate) || a.id - b.id;
}

/** Releases by start date, as the server sends them; a new one is put in its place. */
export function addRelease(releases: readonly Release[], added: Release): Release[] {
  return [...releases, added].sort(byStartDate);
}

/** Puts a new sprint in its place among the sprints of its release. */
export function addSprint(releases: readonly Release[], added: Sprint): Release[] {
  return releases.map((release) =>
    release.id === added.releaseId
      ? { ...release, sprints: [...release.sprints, added].sort(byStartDate) }
      : release,
  );
}

export function weeksLabel(weeks: number): string {
  return weeks === 1 ? '1 week' : `${weeks} weeks`;
}
