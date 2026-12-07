import { WorkItemState } from '../backlog/backlog.model';
import { Sprint } from '../planning/planning.model';

/** Done against total, in points and in stories (US-23). */
export interface Progress {
  readonly donePoints: number;
  readonly totalPoints: number;
  readonly doneStories: number;
  readonly totalStories: number;
}

/** One day of the burndown; `remaining` is null after today. */
export interface BurndownDay {
  readonly date: string;
  readonly remaining: number | null;
  readonly ideal: number;
}

export interface ProjectDashboard {
  readonly projectId: number;
  readonly projectKey: string;
  readonly projectName: string;
  readonly today: string;
  /** The active sprint, else the last closed one; null when no sprint has started. */
  readonly sprint: Sprint | null;
  readonly progress: Progress;
  readonly burndown: readonly BurndownDay[];
  readonly byState: Readonly<Record<'TO_DO' | 'IN_PROGRESS' | 'IN_REVIEW' | 'DONE', number>>;
  readonly lateItems: number;
}

/** The board columns, in order, with their titles. */
export const STATE_ROWS: readonly {
  state: WorkItemState & keyof ProjectDashboard['byState'];
  title: string;
}[] = [
  { state: 'TO_DO', title: 'To do' },
  { state: 'IN_PROGRESS', title: 'In progress' },
  { state: 'IN_REVIEW', title: 'In review' },
  { state: 'DONE', title: 'Done' },
];

/** Done points as a whole percentage of the total; 0 for an empty sprint. */
export function percentDone(progress: Progress): number {
  return progress.totalPoints === 0
    ? 0
    : Math.round((progress.donePoints / progress.totalPoints) * 100);
}

/** The plot area of the burndown, inside its margins. */
export interface ChartFrame {
  readonly width: number;
  readonly height: number;
  readonly left: number;
  readonly right: number;
  readonly top: number;
  readonly bottom: number;
}

export const BURNDOWN_FRAME: ChartFrame = {
  width: 640,
  height: 260,
  left: 40,
  right: 56,
  top: 16,
  bottom: 32,
};

export interface ChartPoint {
  readonly x: number;
  readonly y: number;
}

/** Everything the burndown SVG draws, computed from the days (US-23). */
export interface BurndownGeometry {
  readonly actual: string;
  readonly ideal: string;
  /** One point per day; `actual` is null after today. */
  readonly days: readonly {
    day: BurndownDay;
    x: number;
    actual: ChartPoint | null;
    ideal: ChartPoint;
  }[];
  readonly yTicks: readonly { value: number; y: number }[];
  /** Where the actual line ends: its last known day, for the direct label. */
  readonly lastActual: (ChartPoint & { readonly value: number }) | null;
}

/** A round step giving about four gridlines up to `max`. */
export function tickStep(max: number): number {
  if (max <= 4) {
    return 1;
  }
  const raw = max / 4;
  const magnitude = 10 ** Math.floor(Math.log10(raw));
  const step = [1, 2, 5, 10].map((m) => m * magnitude).find((candidate) => candidate >= raw);
  return step ?? 10 * magnitude;
}

/** Scales the days into the frame: one x per day, points from 0 at the baseline up to the highest value. */
export function burndownGeometry(
  days: readonly BurndownDay[],
  frame: ChartFrame = BURNDOWN_FRAME,
): BurndownGeometry {
  const values = days.flatMap((day) => [day.ideal, day.remaining ?? 0]);
  const step = tickStep(Math.max(1, ...values));
  const top = Math.max(step, Math.ceil(Math.max(1, ...values) / step) * step);
  const plotWidth = frame.width - frame.left - frame.right;
  const plotHeight = frame.height - frame.top - frame.bottom;
  const x = (index: number) =>
    frame.left + (days.length <= 1 ? plotWidth / 2 : (index * plotWidth) / (days.length - 1));
  const y = (value: number) => frame.top + plotHeight - (value / top) * plotHeight;

  const points = days.map((day, index) => ({
    day,
    x: x(index),
    actual: day.remaining === null ? null : { x: x(index), y: y(day.remaining) },
    ideal: { x: x(index), y: y(day.ideal) },
  }));
  const last = points.filter((point) => point.actual !== null).at(-1);
  const known = points.flatMap((point) => (point.actual ? [point.actual] : []));
  const yTicks: { value: number; y: number }[] = [];
  for (let value = 0; value <= top; value += step) {
    yTicks.push({ value, y: y(value) });
  }
  return {
    actual: path(known),
    // The ideal is a straight line: its daily values are rounded, so it is drawn from its two ends.
    ideal: path(points.length > 1 ? [points[0].ideal, points[points.length - 1].ideal] : []),
    days: points,
    yTicks,
    lastActual:
      last?.actual && last.day.remaining !== null
        ? { ...last.actual, value: last.day.remaining }
        : null,
  };
}

function path(points: readonly ChartPoint[]): string {
  return points.map((p, i) => `${i === 0 ? 'M' : 'L'}${round(p.x)},${round(p.y)}`).join(' ');
}

function round(value: number): number {
  return Math.round(value * 10) / 10;
}
