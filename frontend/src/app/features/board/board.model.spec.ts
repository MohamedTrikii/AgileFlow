import { WorkItem } from '../backlog/backlog.model';
import { BoardCard, columns } from './board.model';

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
  return { item: { ...base, id, state }, storyTitle: null, canMove: false };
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
