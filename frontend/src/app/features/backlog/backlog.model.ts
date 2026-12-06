export type WorkItemType = 'EPIC' | 'FEATURE' | 'USER_STORY' | 'TASK';
export type Priority = 'MUST' | 'SHOULD' | 'COULD' | 'WONT';
export type WorkItemState = 'NEW';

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
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface Backlog {
  readonly projectId: number;
  readonly projectKey: string;
  readonly projectName: string;
  /** Whether the current user may create and edit items (decided by the server). */
  readonly canEdit: boolean;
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
}

export interface CreateWorkItemPayload extends UpdateWorkItemPayload {
  readonly type: WorkItemType;
  readonly parentId: number | null;
}

/** An item with its children, for the backlog tree. */
export interface WorkItemNode {
  readonly item: WorkItem;
  readonly children: readonly WorkItemNode[];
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

/** The type created under a parent of this type (US-10); null for a task. */
export const CHILD_TYPE: Readonly<Record<WorkItemType, WorkItemType | null>> = {
  EPIC: 'FEATURE',
  FEATURE: 'USER_STORY',
  USER_STORY: 'TASK',
  TASK: null,
};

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
