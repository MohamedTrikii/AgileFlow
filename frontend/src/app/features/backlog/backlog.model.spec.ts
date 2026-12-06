import {
  Backlog,
  buildTree,
  canEditType,
  isHalfHourStep,
  priorityLabel,
  WorkItem,
} from './backlog.model';

function item(id: number, type: WorkItem['type'], parentId: number | null): WorkItem {
  return {
    id,
    type,
    parentId,
    title: `Item ${id}`,
    description: null,
    priority: 'MUST',
    state: 'NEW',
    storyPoints: null,
    acceptanceCriteria: null,
    remainingHours: null,
    rank: 0,
    createdAt: '2026-12-06T08:00:00Z',
    updatedAt: '2026-12-06T08:00:00Z',
  };
}

describe('buildTree', () => {
  it('puts features under their epic and keeps the list order', () => {
    const tree = buildTree([
      item(1, 'EPIC', null),
      item(2, 'EPIC', null),
      item(3, 'FEATURE', 1),
      item(4, 'FEATURE', 1),
    ]);

    expect(tree.map((n) => n.item.id)).toEqual([1, 2]);
    expect(tree[0].children.map((n) => n.item.id)).toEqual([3, 4]);
    expect(tree[1].children).toEqual([]);
  });

  it('returns no node for an empty backlog', () => {
    expect(buildTree([])).toEqual([]);
  });
});

describe('priorityLabel', () => {
  it("shows Won't for WONT", () => {
    expect(priorityLabel('WONT')).toBe("Won't");
  });
});

describe('canEditType', () => {
  const backlog: Backlog = {
    projectId: 7,
    projectKey: 'AGF',
    projectName: 'AgileFlow',
    canEdit: false,
    canEditTasks: true,
    items: [],
  };

  it('uses canEditTasks for a task and canEdit for every other type', () => {
    expect(canEditType(backlog, 'TASK')).toBe(true);
    expect(canEditType(backlog, 'USER_STORY')).toBe(false);
    expect(canEditType(backlog, 'EPIC')).toBe(false);
  });
});

describe('isHalfHourStep', () => {
  it('accepts whole and half hours only', () => {
    expect([0, 0.5, 6, 999.5].every(isHalfHourStep)).toBe(true);
    expect([0.25, 2.1].some(isHalfHourStep)).toBe(false);
  });
});
