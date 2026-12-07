import { WorkItem } from '../backlog/backlog.model';
import { BoardCard, columns, moveTarget, moveTo, openTasksLabel } from './board.model';

const base: WorkItem = {
  id: 1,
  type: 'USER_STORY',
  parentId: 20,
  title: 'Plan a sprint',
  description: null,
  priority: 'MUST',
  state: 'TO_DO',
  storyPoints: 5,
  acceptanceCriteria: 'Criteria',
  remainingHours: null,
  rank: 0,
  assignee: null,
  backup: null,
  createdAt: '2026-12-06T08:00:00Z',
  updatedAt: '2026-12-06T08:00:00Z',
};

function card(id: number, state: WorkItem['state']): BoardCard {
  return {
    item: { ...base, id, state },
    storyTitle: null,
    canMove: false,
    openTasks: 0,
    canAccept: false,
  };
}

describe('columns', () => {
  it('gives the four columns left to right, even when empty', () => {
    expect(columns([]).map((column) => [column.state, column.title, column.cards.length])).toEqual([
      ['TO_DO', 'To do', 0],
      ['IN_PROGRESS', 'In progress', 0],
      ['IN_REVIEW', 'In review', 0],
      ['DONE', 'Done', 0],
    ]);
  });

  it('sorts each card into the column of its state, keeping the server order', () => {
    const result = columns([
      card(1, 'TO_DO'),
      card(2, 'IN_PROGRESS'),
      card(3, 'TO_DO'),
      card(4, 'DONE'),
    ]);

    expect(result.map((column) => column.cards.map((c) => c.item.id))).toEqual([
      [1, 3],
      [2],
      [],
      [4],
    ]);
  });
});

describe('moveTarget', () => {
  const task: WorkItem = { ...base, type: 'TASK', storyPoints: null, remainingHours: 2 };

  it('goes one column forward or back', () => {
    expect(moveTarget({ ...base, state: 'TO_DO' }, 'forward')).toBe('IN_PROGRESS');
    expect(moveTarget({ ...base, state: 'IN_PROGRESS' }, 'forward')).toBe('IN_REVIEW');
    expect(moveTarget({ ...base, state: 'IN_REVIEW' }, 'back')).toBe('IN_PROGRESS');
    expect(moveTarget({ ...base, state: 'IN_PROGRESS' }, 'back')).toBe('TO_DO');
  });

  it('takes a task on to Done, never a story', () => {
    expect(moveTarget({ ...task, state: 'IN_REVIEW' }, 'forward')).toBe('DONE');
    expect(moveTarget({ ...base, state: 'IN_REVIEW' }, 'forward')).toBeNull();
  });

  it('never moves back from To do nor out of Done', () => {
    expect(moveTarget({ ...base, state: 'TO_DO' }, 'back')).toBeNull();
    expect(moveTarget({ ...task, state: 'DONE' }, 'back')).toBeNull();
    expect(moveTarget({ ...task, state: 'DONE' }, 'forward')).toBeNull();
    expect(moveTarget({ ...base, state: 'READY' }, 'forward')).toBeNull();
  });
});

describe('moveTo', () => {
  it('finds the move that reaches a column, for a card the user may move', () => {
    const mine: BoardCard = {
      ...card(1, 'IN_PROGRESS'),
      canMove: true,
      openTasks: 0,
      canAccept: false,
    };

    expect(moveTo(mine, 'IN_REVIEW')).toBe('forward');
    expect(moveTo(mine, 'TO_DO')).toBe('back');
    expect(moveTo(mine, 'DONE')).toBeNull();
    expect(moveTo(mine, 'IN_PROGRESS')).toBeNull();
  });

  it('never moves a card of someone else', () => {
    expect(moveTo(card(1, 'IN_PROGRESS'), 'IN_REVIEW')).toBeNull();
  });
});

describe('openTasksLabel', () => {
  it('counts the open tasks', () => {
    expect(openTasksLabel(1)).toBe('1 task open');
    expect(openTasksLabel(3)).toBe('3 tasks open');
  });
});
