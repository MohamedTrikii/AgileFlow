import { buildTree, priorityLabel, WorkItem } from './backlog.model';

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
