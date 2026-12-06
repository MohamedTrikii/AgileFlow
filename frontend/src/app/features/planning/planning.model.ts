/** Same limits as the backend (US-14). */
export const RELEASE_NAME_MIN = 3;
export const RELEASE_NAME_MAX = 80;

/** A release of a project's planning; dates are `yyyy-MM-dd`, both inclusive. */
export interface Release {
  readonly id: number;
  readonly name: string;
  readonly startDate: string;
  readonly endDate: string;
  /** Length in whole weeks, rounded up. */
  readonly weeks: number;
}

export interface Planning {
  readonly projectId: number;
  readonly projectKey: string;
  readonly projectName: string;
  /** Whether the caller may create releases: the team lead or an administrator. */
  readonly canManage: boolean;
  readonly releases: readonly Release[];
}

export interface CreateReleasePayload {
  readonly name: string;
  readonly startDate: string;
  readonly endDate: string;
}

/** Releases by start date, as the server sends them; a new one is put in its place. */
export function addRelease(releases: readonly Release[], added: Release): Release[] {
  return [...releases, added].sort((a, b) => a.startDate.localeCompare(b.startDate) || a.id - b.id);
}

export function weeksLabel(weeks: number): string {
  return weeks === 1 ? '1 week' : `${weeks} weeks`;
}
