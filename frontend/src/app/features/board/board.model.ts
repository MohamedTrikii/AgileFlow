import { WorkItem, WorkItemState } from '../backlog/backlog.model';
import { Sprint } from '../planning/planning.model';

/** A story or a task of the active sprint (US-20). */
export interface BoardCard {
  readonly item: WorkItem;
  /** Tasks only: the title of their story. */
  readonly storyTitle: string | null;
  /** Whether the current user may move the card: its assignee or backup (US-21). */
  readonly canMove: boolean;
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
