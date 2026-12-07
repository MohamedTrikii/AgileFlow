import {
  Backlog,
  buildTree,
  canEditType,
  filterTree,
  initials,
  isAssignable,
  isFiltering,
  isHalfHourStep,
  mergeGroup,
  moveInGroup,
  NO_FILTER,
  priorityLabel,
  sortByRank,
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
    assignee: null,
    backup: null,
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
    canAssign: false,
    members: [],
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

describe('ranking (US-11)', () => {
  const ranked = (id: number, parentId: number | null, rank: number): WorkItem => ({
    ...item(id, parentId === null ? 'EPIC' : 'FEATURE', parentId),
    rank,
  });
  const a = ranked(1, null, 0);
  const b = ranked(2, null, 1);
  const c = ranked(3, null, 2);
  const child = ranked(4, 1, 0);

  it('sorts each sibling group by rank, ties by id', () => {
    expect(sortByRank([c, ranked(9, null, 0), a, b]).map((i) => i.id)).toEqual([1, 9, 2, 3]);
  });

  it('moves an item inside its group and renumbers the group from 0', () => {
    const items = moveInGroup([a, b, c, child], c, 0);

    expect(sortByRank(items.filter((i) => i.parentId === null)).map((i) => [i.id, i.rank])).toEqual(
      [
        [3, 0],
        [1, 1],
        [2, 2],
      ],
    );
    expect(items.find((i) => i.id === 4)).toBe(child);
  });

  it("puts the server's answer for one group in place", () => {
    const fromServer = [
      { ...b, rank: 0 },
      { ...a, rank: 1 },
    ];

    expect(mergeGroup([a, b, child], fromServer)).toEqual([fromServer[1], fromServer[0], child]);
  });
});

describe('filterTree (US-11)', () => {
  const epic = item(1, 'EPIC', null);
  const feature = { ...item(2, 'FEATURE', 1), priority: 'COULD' as const };
  const story = item(3, 'USER_STORY', 2);
  const tree = buildTree([epic, feature, story]);

  it('returns the tree unchanged without a filter', () => {
    expect(filterTree(tree, NO_FILTER)).toBe(tree);
  });

  it('keeps the matching items with their ancestors, dimmed', () => {
    const filtered = filterTree(tree, { ...NO_FILTER, type: 'USER_STORY' });

    expect(filtered[0].item.id).toBe(1);
    expect(filtered[0].dimmed).toBe(true);
    expect(filtered[0].children[0].dimmed).toBe(true);
    expect(filtered[0].children[0].children[0]).toMatchObject({ item: story, dimmed: false });
  });

  it('drops the branches with no match', () => {
    const filtered = filterTree(tree, { ...NO_FILTER, priority: 'COULD' });

    expect(filtered[0].children[0]).toMatchObject({ item: feature, dimmed: false, children: [] });
    expect(filterTree(tree, { ...NO_FILTER, priority: 'WONT' })).toEqual([]);
  });

  it('says whether a filter is on', () => {
    expect(isFiltering(NO_FILTER)).toBe(false);
    expect(isFiltering({ ...NO_FILTER, state: 'NEW' })).toBe(true);
  });
});

describe('assignment helpers (US-19)', () => {
  it('assigns stories and tasks only', () => {
    expect(isAssignable(item(1, 'USER_STORY', 2))).toBe(true);
    expect(isAssignable(item(1, 'TASK', 2))).toBe(true);
    expect(isAssignable(item(1, 'EPIC', null))).toBe(false);
    expect(isAssignable(item(1, 'FEATURE', 2))).toBe(false);
  });

  it('turns a name into at most two initials', () => {
    expect(initials({ id: 1, fullName: 'Karim Dev' })).toBe('KD');
    expect(initials({ id: 1, fullName: '  nour   ben salah ' })).toBe('NB');
    expect(initials({ id: 1, fullName: 'Ali' })).toBe('A');
  });
});
