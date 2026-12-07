import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { WorkItem } from '../backlog/backlog.model';
import { Board } from './board.model';
import { BoardPage } from './board-page';
import { BoardService } from './board.service';

const story: WorkItem = {
  id: 30,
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
  assignee: { id: 2, fullName: 'Karim Dev' },
  backup: null,
  createdAt: '2026-12-06T08:00:00Z',
  updatedAt: '2026-12-06T08:00:00Z',
};
const task: WorkItem = {
  ...story,
  id: 31,
  type: 'TASK',
  parentId: 30,
  title: 'Write the migration',
  state: 'IN_PROGRESS',
  storyPoints: null,
  acceptanceCriteria: null,
  remainingHours: 4,
  assignee: null,
};
const done: WorkItem = { ...story, id: 32, title: 'Log in', state: 'DONE', storyPoints: 3 };

function board(change: Partial<Board> = {}): Board {
  return {
    projectId: 7,
    projectKey: 'AGF',
    projectName: 'AgileFlow',
    sprint: {
      id: 1,
      releaseId: 3,
      name: 'Sprint 1',
      goal: 'Run a sprint',
      startDate: '2027-01-04',
      endDate: '2027-01-15',
      capacity: 30,
      state: 'ACTIVE',
      load: 8,
    },
    cards: [
      { item: story, storyTitle: null, canMove: true, openTasks: 0, canAccept: false },
      { item: task, storyTitle: 'Plan a sprint', canMove: false, openTasks: 0, canAccept: false },
      { item: done, storyTitle: null, canMove: false, openTasks: 0, canAccept: false },
    ],
    ...change,
  };
}

describe('BoardPage', () => {
  const service = { board: vi.fn(), move: vi.fn(), accept: vi.fn() };
  const dialog = { open: vi.fn() };

  beforeEach(async () => {
    vi.resetAllMocks();
    await TestBed.configureTestingModule({
      imports: [BoardPage],
      providers: [provideRouter([]), { provide: BoardService, useValue: service }],
    })
      .overrideProvider(MatDialog, { useValue: dialog })
      .compileComponents();
  });

  function render() {
    const fixture = TestBed.createComponent(BoardPage);
    fixture.componentRef.setInput('id', '7');
    fixture.detectChanges();
    return { fixture, el: fixture.nativeElement as HTMLElement };
  }

  function column(el: HTMLElement, state: string): HTMLElement {
    return el.querySelector(`[data-column="${state}"]`) as HTMLElement;
  }

  it('shows the sprint and four columns with their card counts', () => {
    service.board.mockReturnValue(of(board()));
    const { el } = render();

    expect(service.board).toHaveBeenCalledWith(7);
    expect(el.textContent).toContain('Board · AGF');
    expect(el.textContent).toContain('Sprint 1');
    expect(el.textContent).toContain('Run a sprint');
    const headings = Array.from(el.querySelectorAll('[data-column] h2')).map((h) =>
      h.textContent?.replace(/\s+/g, ' ').trim(),
    );
    expect(headings).toEqual(['To do 1', 'In progress 1', 'In review 0', 'Done 1']);
    expect(column(el, 'IN_REVIEW').textContent).toContain('Nothing here.');
  });

  it('shows each card with its type, points or hours, story and assignee', () => {
    service.board.mockReturnValue(of(board()));
    const { el } = render();

    const storyCard = column(el, 'TO_DO').querySelector('[data-card="30"]') as HTMLElement;
    expect(storyCard.textContent).toContain('Plan a sprint');
    expect(storyCard.querySelector('.points')?.textContent?.trim()).toBe('5');
    expect(storyCard.textContent).toContain('KD');

    const taskCard = column(el, 'IN_PROGRESS').querySelector('[data-card="31"]') as HTMLElement;
    expect(taskCard.textContent).toContain('Write the migration');
    expect(taskCard.textContent).toContain('4 h');
    expect(taskCard.querySelector('.story')?.textContent).toContain('Plan a sprint');
    expect(taskCard.textContent).toContain('Unassigned');

    expect(column(el, 'DONE').querySelector('[data-card="32"]')).not.toBeNull();
  });

  it('without an active sprint, says so and links to the planning', () => {
    service.board.mockReturnValue(of(board({ sprint: null, cards: [] })));
    const { el } = render();

    expect(el.textContent).toContain('No active sprint');
    expect(el.querySelector('[data-column]')).toBeNull();
    expect(el.querySelector('a[href="/projects/7/planning"]')).not.toBeNull();
  });

  it('refresh reloads the board in place', () => {
    service.board.mockReturnValue(of(board()));
    const { fixture, el } = render();
    service.board.mockReturnValue(
      of(
        board({
          cards: [
            {
              item: { ...story, state: 'IN_PROGRESS' },
              storyTitle: null,
              canMove: true,
              openTasks: 0,
              canAccept: false,
            },
          ],
        }),
      ),
    );

    (el.querySelector('[data-action="refresh"]') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(service.board).toHaveBeenCalledTimes(2);
    expect(column(el, 'IN_PROGRESS').querySelector('[data-card="30"]')).not.toBeNull();
    expect(column(el, 'TO_DO').querySelector('[data-card]')).toBeNull();
  });

  it('a failed refresh keeps the board and says why', () => {
    service.board.mockReturnValue(of(board()));
    const { fixture, el } = render();
    service.board.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 0, statusText: 'Unknown Error' })),
    );

    (el.querySelector('[data-action="refresh"]') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'The board was not refreshed',
    );
    expect(column(el, 'TO_DO').querySelector('[data-card="30"]')).not.toBeNull();
  });

  it('a failed first load shows the error with a retry', () => {
    service.board.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 403, error: { message: 'Not your project' } }),
      ),
    );
    const { el } = render();

    expect(el.textContent).toContain('Could not load the board');
    expect(el.querySelector('[data-column]')).toBeNull();
  });

  describe('moves (US-21)', () => {
    function cardEl(el: HTMLElement, id: number): HTMLElement {
      return el.querySelector(`[data-card="${id}"]`) as HTMLElement;
    }

    it('shows arrows only on the cards the user may move, towards allowed columns', () => {
      service.board.mockReturnValue(of(board()));
      const { el } = render();

      const storyCard = cardEl(el, 30);
      expect(storyCard.querySelector('[data-action="forward"]')?.getAttribute('aria-label')).toBe(
        'Move Plan a sprint to In progress',
      );
      expect(storyCard.querySelector('[data-action="back"]')).toBeNull();
      expect(cardEl(el, 31).querySelector('[data-action]')).toBeNull();
      expect(cardEl(el, 32).querySelector('[data-action]')).toBeNull();
    });

    it('moves a card with its arrow and shows the board the server answers', () => {
      service.board.mockReturnValue(of(board()));
      service.move.mockReturnValue(
        of(
          board({
            cards: [
              {
                item: { ...story, state: 'IN_PROGRESS' },
                storyTitle: null,
                canMove: true,
                openTasks: 0,
                canAccept: false,
              },
            ],
          }),
        ),
      );
      const { fixture, el } = render();

      (cardEl(el, 30).querySelector('[data-action="forward"]') as HTMLButtonElement).click();
      fixture.detectChanges();

      expect(service.move).toHaveBeenCalledWith(7, 30, 'forward', 'TO_DO');
      expect(column(el, 'IN_PROGRESS').querySelector('[data-card="30"]')).not.toBeNull();
      expect(cardEl(el, 30).querySelector('[data-action="back"]')).not.toBeNull();
    });

    it('a refused move says why and shows the board as the server has it', () => {
      service.board.mockReturnValue(of(board()));
      const { fixture, el } = render();
      service.move.mockReturnValue(
        throwError(
          () =>
            new HttpErrorResponse({
              status: 409,
              error: {
                message: 'This item has moved since your board was loaded: it is now IN_PROGRESS',
              },
            }),
        ),
      );
      service.board.mockReturnValue(
        of(
          board({
            cards: [
              {
                item: { ...story, state: 'IN_PROGRESS' },
                storyTitle: null,
                canMove: true,
                openTasks: 0,
                canAccept: false,
              },
            ],
          }),
        ),
      );

      (cardEl(el, 30).querySelector('[data-action="forward"]') as HTMLButtonElement).click();
      fixture.detectChanges();

      expect(el.querySelector('[role="alert"]')?.textContent).toContain('The card was not moved');
      expect(service.board).toHaveBeenCalledTimes(2);
      expect(column(el, 'IN_PROGRESS').querySelector('[data-card="30"]')).not.toBeNull();
    });

    it('a drop on the next column moves the card; other columns refuse it', () => {
      service.board.mockReturnValue(of(board()));
      service.move.mockReturnValue(of(board()));
      const { fixture } = render();
      const page = fixture.componentInstance;
      const mine = board().cards[0];
      const list = (state: string) => ({ data: state });

      expect(page['canEnter']({ data: mine } as never, list('IN_PROGRESS') as never)).toBe(true);
      expect(page['canEnter']({ data: mine } as never, list('IN_REVIEW') as never)).toBe(false);
      expect(
        page['canEnter']({ data: board().cards[1] } as never, list('IN_REVIEW') as never),
      ).toBe(false);

      const from = list('TO_DO');
      page['drop']({ item: { data: mine }, previousContainer: from, container: from } as never);
      expect(service.move).not.toHaveBeenCalled();
      page['drop']({
        item: { data: mine },
        previousContainer: from,
        container: list('IN_PROGRESS'),
      } as never);
      expect(service.move).toHaveBeenCalledWith(7, 30, 'forward', 'TO_DO');
    });
  });

  describe('accepting a story (US-22)', () => {
    const inReview: WorkItem = { ...story, state: 'IN_REVIEW' };

    function reviewBoard(openTasks: number, canAccept: boolean): Board {
      return board({
        cards: [{ item: inReview, storyTitle: null, canMove: true, openTasks, canAccept }],
      });
    }

    it('says how many tasks are open and offers no Accept meanwhile', () => {
      service.board.mockReturnValue(of(reviewBoard(2, false)));
      const { el } = render();

      expect(el.querySelector('[data-hint="open-tasks"]')?.textContent?.trim()).toBe(
        '2 tasks open',
      );
      expect(el.querySelector('[data-action="accept"]')).toBeNull();
    });

    it('accepts after the confirmation and shows the story in Done', () => {
      service.board.mockReturnValue(of(reviewBoard(0, true)));
      service.accept.mockReturnValue(
        of(
          board({
            cards: [
              {
                item: { ...inReview, state: 'DONE' },
                storyTitle: null,
                canMove: false,
                openTasks: 0,
                canAccept: false,
              },
            ],
          }),
        ),
      );
      dialog.open.mockReturnValue({ afterClosed: () => of(true) });
      const { fixture, el } = render();

      (el.querySelector('[data-action="accept"]') as HTMLButtonElement).click();
      fixture.detectChanges();

      expect(dialog.open.mock.calls[0][1].data.title).toBe('Accept Plan a sprint?');
      expect(service.accept).toHaveBeenCalledWith(7, 30);
      expect(column(el, 'DONE').querySelector('[data-card="30"]')).not.toBeNull();
      expect(el.querySelector('[data-action="accept"]')).toBeNull();
    });

    it('does nothing when the confirmation is cancelled', () => {
      service.board.mockReturnValue(of(reviewBoard(0, true)));
      dialog.open.mockReturnValue({ afterClosed: () => of(false) });
      const { el } = render();

      (el.querySelector('[data-action="accept"]') as HTMLButtonElement).click();

      expect(service.accept).not.toHaveBeenCalled();
    });

    it('a refused accept says why and reloads the board', () => {
      service.board.mockReturnValue(of(reviewBoard(0, true)));
      service.accept.mockReturnValue(
        throwError(
          () =>
            new HttpErrorResponse({ status: 409, error: { message: '1 task is not Done yet' } }),
        ),
      );
      dialog.open.mockReturnValue({ afterClosed: () => of(true) });
      const { fixture, el } = render();

      (el.querySelector('[data-action="accept"]') as HTMLButtonElement).click();
      fixture.detectChanges();

      expect(el.querySelector('[role="alert"]')?.textContent).toContain(
        'Plan a sprint was not accepted',
      );
      expect(service.board).toHaveBeenCalledTimes(2);
    });
  });
});
