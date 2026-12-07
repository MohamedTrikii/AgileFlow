import { WorkItem, WorkItemState } from '../backlog/backlog.model';
import { Sprint } from '../planning/planning.model';

/** A story or a task of the active sprint (US-20). */
export interface BoardCard {
  readonly item: WorkItem;
  /** Tasks only: the title of their story. */
  readonly storyTitle: string | null;
  /** Whether the current user may move the card: its assignee or backup (US-21). */
  readonly canMove: boolean;
  /** A story's tasks not yet Done; 0 for a task (US-22). */
  readonly openTasks: number;
  /** Whether the current user may accept the story now: product owner, in review, no open task (US-22). */
  readonly canAccept: boolean;
}

export interface Board {
  readonly projectId: number;
  readonly projectKey: string;
  readonly projectName: string;
  /** The active sprint, or null when none is active. */
  readonly sprint: Sprint | null;
  /** In backlog order, each task right after its story. */
  readonly cards: readonly BoardCard[];
}

export interface BoardColumn {
  readonly state: WorkItemState;
  readonly title: string;
  readonly cards: readonly BoardCard[];
}

/** The columns of the board, left to right (US-20). */
export const BOARD_STATES: readonly { state: WorkItemState; title: string }[] = [
  { state: 'TO_DO', title: 'To do' },
  { state: 'IN_PROGRESS', title: 'In progress' },
  { state: 'IN_REVIEW', title: 'In review' },
  { state: 'DONE', title: 'Done' },
];

/** The cards sorted into the four columns, each keeping the server's order. */
export function columns(cards: readonly BoardCard[]): BoardColumn[] {
  return BOARD_STATES.map(({ state, title }) => ({
    state,
    title,
    cards: cards.filter((card) => card.item.state === state),
  }));
}

/** A move one column on the board (US-21), as the server names it. */
export type BoardMove = 'forward' | 'back';

/**
 * Where a move takes an item, or null when the server refuses it (US-21): one column at a time, a task on to
 * Done, never a story (the product owner accepts it, US-22), and Done never moves.
 */
export function moveTarget(item: WorkItem, move: BoardMove): WorkItemState | null {
  const index = BOARD_STATES.findIndex(({ state }) => state === item.state);
  if (index < 0 || item.state === 'DONE') {
    return null;
  }
  const target = BOARD_STATES[index + (move === 'forward' ? 1 : -1)]?.state ?? null;
  return target === 'DONE' && item.type !== 'TASK' ? null : target;
}

/** The move that takes a card to the column of `state`, or null when none does. */
export function moveTo(card: BoardCard, state: WorkItemState): BoardMove | null {
  if (!card.canMove) {
    return null;
  }
  const moves: BoardMove[] = ['forward', 'back'];
  return moves.find((move) => moveTarget(card.item, move) === state) ?? null;
}

/** The title of the column of `state`. */
export function columnTitle(state: WorkItemState): string {
  return BOARD_STATES.find((column) => column.state === state)?.title ?? state;
}

/** "1 task open", "3 tasks open". */
export function openTasksLabel(count: number): string {
  return `${count} ${count === 1 ? 'task' : 'tasks'} open`;
}
