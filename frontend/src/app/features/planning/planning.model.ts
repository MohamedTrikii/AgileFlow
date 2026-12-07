import { WorkItem } from '../backlog/backlog.model';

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
  /** Story points of its user stories (US-16). */
  readonly load: number;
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

/** One sprint as its planning screen shows it (US-16). */
export interface SprintPlan {
  readonly projectId: number;
  readonly projectKey: string;
  readonly projectName: string;
  /** Whether the caller may plan: the team lead or an administrator. */
  readonly canManage: boolean;
  readonly sprint: Sprint;
  /** The sprint's user stories, in backlog order. */
  readonly stories: readonly WorkItem[];
  /** The project's Ready stories, in backlog order. */
  readonly candidates: readonly WorkItem[];
}

/** How full a sprint is: its load against its capacity (US-16). */
export interface LoadGauge {
  /** Width of the bar, 0 to 100, capped when over capacity. */
  readonly percent: number;
  readonly over: boolean;
  /** Points left before the capacity, or beyond it (negative). */
  readonly remaining: number;
}

export function loadGauge(load: number, capacity: number): LoadGauge {
  return {
    percent: Math.min(100, Math.round((load / capacity) * 100)),
    over: load > capacity,
    remaining: capacity - load,
  };
}

/** Whether the team lead may still change what a sprint holds: only before it starts. */
export function isOpenForPlanning(sprint: Sprint): boolean {
  return sprint.state === 'PLANNED';
}

/**
 * Why the team lead cannot start this sprint yet, as the server will answer (US-17), or null. Another active
 * sprint is only known to the server.
 */
export function startBlocker(plan: SprintPlan): string | null {
  if (plan.stories.length === 0) {
    return 'Plan at least one story before starting the sprint.';
  }
  const over = plan.sprint.load - plan.sprint.capacity;
  return over > 0 ? `Take ${over} points out: the load is over the capacity.` : null;
}

/** "1 story", "3 stories". */
export function storiesLabel(count: number): string {
  return count === 1 ? '1 story' : `${count} stories`;
}

/** What a closed sprint delivered and what went back to the backlog (US-18). */
export interface SprintOutcome {
  readonly doneStories: number;
  readonly donePoints: number;
  readonly returnedStories: number;
  readonly returnedPoints: number;
}

export interface SprintClose {
  readonly summary: SprintOutcome;
  readonly plan: SprintPlan;
}

/** The outcome closing the sprint now would have, counted as the server counts it (US-18). */
export function expectedOutcome(plan: SprintPlan): SprintOutcome {
  const done = plan.stories.filter((story) => story.state === 'DONE');
  const returned = plan.stories.filter((story) => story.state !== 'DONE');
  const points = (stories: readonly WorkItem[]) =>
    stories.reduce((sum, story) => sum + (story.storyPoints ?? 0), 0);
  return {
    doneStories: done.length,
    donePoints: points(done),
    returnedStories: returned.length,
    returnedPoints: points(returned),
  };
}

/** "2 stories (8 points) done, 1 story (3 points) back to the backlog." */
export function outcomeLabel(outcome: SprintOutcome): string {
  return (
    `${storiesLabel(outcome.doneStories)} (${outcome.donePoints} points) done, ` +
    `${storiesLabel(outcome.returnedStories)} (${outcome.returnedPoints} points) back to the backlog.`
  );
}
