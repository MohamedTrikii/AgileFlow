export type WorkItemType = 'EPIC' | 'FEATURE' | 'USER_STORY' | 'TASK';
export type Priority = 'MUST' | 'SHOULD' | 'COULD' | 'WONT';
/** Life cycle of an item (spec US-13): epics and features stay NEW, a task is never READY. */
export type WorkItemState = 'NEW' | 'READY' | 'TO_DO' | 'IN_PROGRESS' | 'IN_REVIEW' | 'DONE';

export interface WorkItem {
  readonly id: number;
  readonly type: WorkItemType;
  /** null for an epic. */
  readonly parentId: number | null;
  readonly title: string;
  readonly description: string | null;
  readonly priority: Priority;
  readonly state: WorkItemState;
  /** User stories only. */
  readonly storyPoints: number | null;
  /** User stories only. */
  readonly acceptanceCriteria: string | null;
  /** Tasks only: hours of work left. */
  readonly remainingHours: number | null;
  /** Position among the items with the same parent, from 0 (US-11). */
  readonly rank: number;
  /** Stories and tasks only; null when nobody is assigned (US-19). */
  readonly assignee: Person | null;
  /** Stories and tasks only; takes over from the assignee (US-19). */
  readonly backup: Person | null;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface Backlog {
  readonly projectId: number;
  readonly projectKey: string;
  readonly projectName: string;
  /** Whether the current user may create and edit epics, features and stories (decided by the server). */
  readonly canEdit: boolean;
  /** Whether the current user may create and edit tasks: any team member (US-09). */
  readonly canEditTasks: boolean;
  /** Whether the current user may assign stories and tasks: the team lead or an administrator (US-19). */
  readonly canAssign: boolean;
  /** The team's active members by name: who may be assigned. */
  readonly members: readonly Person[];
  readonly items: readonly WorkItem[];
}

export interface UpdateWorkItemPayload {
  readonly title: string;
  readonly description: string | null;
  readonly priority: Priority;
  /** User stories only; null otherwise. */
  readonly storyPoints: number | null;
  /** User stories only; null otherwise. */
  readonly acceptanceCriteria: string | null;
  /** Tasks only, required on a task; null otherwise. */
  readonly remainingHours: number | null;
}

export interface CreateWorkItemPayload extends UpdateWorkItemPayload {
  readonly type: WorkItemType;
  readonly parentId: number | null;
}

/** An item with its children, for the backlog tree. */
export interface WorkItemNode {
  readonly item: WorkItem;
  readonly children: readonly WorkItemNode[];
  /** Shown only because a descendant matches the filters (US-11). */
  readonly dimmed?: boolean;
}

export const PRIORITIES: readonly { value: Priority; label: string }[] = [
  { value: 'MUST', label: 'Must' },
  { value: 'SHOULD', label: 'Should' },
  { value: 'COULD', label: 'Could' },
  { value: 'WONT', label: "Won't" },
];

export const TYPE_LABELS: Readonly<Record<WorkItemType, string>> = {
  EPIC: 'Epic',
  FEATURE: 'Feature',
  USER_STORY: 'User story',
  TASK: 'Task',
};

/** Same limits as the backend (WorkItem.java). */
export const TITLE_MIN = 3;
export const TITLE_MAX = 200;
export const DESCRIPTION_MAX = 4000;
export const ACCEPTANCE_CRITERIA_MAX = 4000;
/** Fibonacci scale; above 8 the team splits the story (Definition of Ready). */
export const STORY_POINTS: readonly number[] = [1, 2, 3, 5, 8, 13];
/** Definition of Ready (US-13): a story is planned with 8 points or less. */
export const MAX_READY_POINTS = 8;
/** A task's remaining work: 0 to 999.5 hours, in half-hour steps (US-09). */
export const REMAINING_HOURS_MAX = 999.5;
export const REMAINING_HOURS_STEP = 0.5;

/** The type created under a parent of this type (US-10); null for a task. */
export const CHILD_TYPE: Readonly<Record<WorkItemType, WorkItemType | null>> = {
  EPIC: 'FEATURE',
  FEATURE: 'USER_STORY',
  USER_STORY: 'TASK',
  TASK: null,
};

/** Whether the current user may create or edit an item of this type: tasks belong to the whole team. */
export function canEditType(backlog: Backlog, type: WorkItemType): boolean {
  return type === 'TASK' ? backlog.canEditTasks : backlog.canEdit;
}

/** Whether `hours` is a whole number of half hours. */
export function isHalfHourStep(hours: number): boolean {
  return Number.isInteger(hours / REMAINING_HOURS_STEP);
}

export function priorityLabel(priority: Priority): string {
  return PRIORITIES.find((p) => p.value === priority)?.label ?? priority;
}

/** Turns the flat list from the API into roots (epics) with their descendants, keeping the list order. */
export function buildTree(items: readonly WorkItem[]): WorkItemNode[] {
  const childrenOf = new Map<number | null, WorkItem[]>();
  for (const item of items) {
    const siblings = childrenOf.get(item.parentId) ?? [];
    siblings.push(item);
    childrenOf.set(item.parentId, siblings);
  }
  const toNode = (item: WorkItem): WorkItemNode => ({
    item,
    children: (childrenOf.get(item.id) ?? []).map(toNode),
  });
  return (childrenOf.get(null) ?? []).map(toNode);
}

export const STATE_LABELS: Readonly<Record<WorkItemState, string>> = {
  NEW: 'New',
  READY: 'Ready',
  TO_DO: 'To do',
  IN_PROGRESS: 'In progress',
  IN_REVIEW: 'In review',
  DONE: 'Done',
};

/** Filters of the backlog page (US-11); null means any value. */
export interface BacklogFilter {
  readonly type: WorkItemType | null;
  readonly state: WorkItemState | null;
  readonly priority: Priority | null;
}

export const NO_FILTER: BacklogFilter = { type: null, state: null, priority: null };

export function isFiltering(filter: BacklogFilter): boolean {
  return filter.type !== null || filter.state !== null || filter.priority !== null;
}

function matches(item: WorkItem, filter: BacklogFilter): boolean {
  return (
    (filter.type === null || item.type === filter.type) &&
    (filter.state === null || item.state === filter.state) &&
    (filter.priority === null || item.priority === filter.priority)
  );
}

/**
 * Keeps the items that match the filter, with their ancestors so the tree keeps its context; an ancestor
 * that does not match itself is marked `dimmed`.
 */
export function filterTree(
  nodes: readonly WorkItemNode[],
  filter: BacklogFilter,
): readonly WorkItemNode[] {
  if (!isFiltering(filter)) {
    return nodes;
  }
  const visit = (node: WorkItemNode): WorkItemNode | null => {
    const children = node.children.map(visit).filter((child) => child !== null);
    const itself = matches(node.item, filter);
    return itself || children.length > 0 ? { item: node.item, children, dimmed: !itself } : null;
  };
  return nodes.map(visit).filter((node) => node !== null);
}

/** Every sibling group in rank order, ties by id, as the server lists them. */
export function sortByRank(items: readonly WorkItem[]): WorkItem[] {
  return [...items].sort((a, b) => a.rank - b.rank || a.id - b.id);
}

/** The items once `moved` is at `target` in its sibling group, ranks renumbered from 0 (as the server does). */
export function moveInGroup(
  items: readonly WorkItem[],
  moved: WorkItem,
  target: number,
): WorkItem[] {
  const group = sortByRank(items.filter((item) => item.parentId === moved.parentId));
  const others = group.filter((item) => item.id !== moved.id);
  others.splice(target, 0, moved);
  const newRank = new Map(others.map((item, position) => [item.id, position]));
  return items.map((item) => {
    const rank = newRank.get(item.id);
    return rank === undefined ? item : { ...item, rank };
  });
}

/** The items with the server's answer for one sibling group put in place. */
export function mergeGroup(items: readonly WorkItem[], group: readonly WorkItem[]): WorkItem[] {
  const fromServer = new Map(group.map((item) => [item.id, item]));
  return items.map((item) => fromServer.get(item.id) ?? item);
}

/** A team member as the backlog shows them (US-19). */
export interface Person {
  readonly id: number;
  readonly fullName: string;
}

/** The pair the team lead sends; both null clear it (US-19). */
export interface AssignmentPayload {
  readonly assigneeId: number | null;
  readonly backupId: number | null;
}

/** Only stories and tasks have an assignee and a backup (US-19). */
export function isAssignable(item: WorkItem): boolean {
  return item.type === 'USER_STORY' || item.type === 'TASK';
}

/** Initials for a small avatar: "Karim Dev" → "KD". */
export function initials(person: Person): string {
  return person.fullName
    .split(/\s+/)
    .filter((part) => part.length > 0)
    .slice(0, 2)
    .map((part) => part[0].toUpperCase())
    .join('');
}

/** A Done item never changes again (US-22): no edit, no assignment, no new task under it. */
export function isDone(item: WorkItem): boolean {
  return item.state === 'DONE';
}
