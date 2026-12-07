import {
  addRelease,
  addSprint,
  expectedOutcome,
  isOpenForPlanning,
  loadGauge,
  outcomeLabel,
  Release,
  Sprint,
  SprintPlan,
  startBlocker,
  storiesLabel,
  weeksLabel,
} from './planning.model';
import { WorkItem } from '../backlog/backlog.model';

const r1: Release = {
  id: 1,
  name: 'R1',
  startDate: '2027-01-04',
  endDate: '2027-02-26',
  weeks: 8,
  sprints: [],
};
const r3: Release = {
  id: 3,
  name: 'R3',
  startDate: '2027-05-03',
  endDate: '2027-06-25',
  weeks: 8,
  sprints: [],
};

describe('planning model', () => {
  it('puts a new release in its place by start date', () => {
    const r2: Release = {
      ...r1,
      id: 2,
      name: 'R2',
      startDate: '2027-03-01',
      endDate: '2027-04-30',
    };

    expect(addRelease([r1, r3], r2).map((r) => r.name)).toEqual(['R1', 'R2', 'R3']);
    expect(addRelease([], r1)).toEqual([r1]);
  });

  it('does not change the list it is given', () => {
    const releases = [r3];
    addRelease(releases, r1);

    expect(releases).toEqual([r3]);
  });

  it('says week or weeks', () => {
    expect(weeksLabel(1)).toBe('1 week');
    expect(weeksLabel(8)).toBe('8 weeks');
  });

  it('puts a new sprint in its place among the sprints of its release only', () => {
    const s1: Sprint = {
      id: 10,
      releaseId: 1,
      name: 'Sprint 1',
      goal: null,
      startDate: '2027-01-04',
      endDate: '2027-01-15',
      capacity: 30,
      state: 'PLANNED',
      load: 0,
    };
    const s2: Sprint = { ...s1, id: 11, name: 'Sprint 2', startDate: '2027-01-18' };
    const releases = [{ ...r1, sprints: [s2] }, r3];

    const updated = addSprint(releases, s1);

    expect(updated[0].sprints.map((s) => s.name)).toEqual(['Sprint 1', 'Sprint 2']);
    expect(updated[1]).toBe(r3);
    expect(releases[0].sprints).toEqual([s2]);
  });
});

describe('sprint load (US-16)', () => {
  it('fills the bar with the load against the capacity', () => {
    expect(loadGauge(15, 30)).toEqual({ percent: 50, over: false, remaining: 15 });
    expect(loadGauge(30, 30)).toEqual({ percent: 100, over: false, remaining: 0 });
  });

  it('caps the bar and flags a load over the capacity', () => {
    expect(loadGauge(36, 30)).toEqual({ percent: 100, over: true, remaining: -6 });
  });

  it('lets the team lead change a sprint until it starts', () => {
    const planned = { state: 'PLANNED' } as Sprint;
    expect(isOpenForPlanning(planned)).toBe(true);
    expect(isOpenForPlanning({ ...planned, state: 'ACTIVE' })).toBe(false);
    expect(isOpenForPlanning({ ...planned, state: 'CLOSED' })).toBe(false);
  });
});

describe('start blocker (US-17)', () => {
  const sprint = { capacity: 30, load: 0 } as Sprint;
  const story = { id: 1 } as WorkItem;
  const plan = (load: number, stories: WorkItem[]) =>
    ({ sprint: { ...sprint, load }, stories, candidates: [] }) as unknown as SprintPlan;

  it('names what keeps a sprint from starting, as the server will', () => {
    expect(startBlocker(plan(0, []))).toContain('Plan at least one story');
    expect(startBlocker(plan(36, [story]))).toBe(
      'Take 6 points out: the load is over the capacity.',
    );
  });

  it('lets a sprint within its capacity start, the limit included', () => {
    expect(startBlocker(plan(30, [story]))).toBeNull();
  });

  it('counts stories in words', () => {
    expect(storiesLabel(1)).toBe('1 story');
    expect(storiesLabel(3)).toBe('3 stories');
  });
});

describe('sprint outcome (US-18)', () => {
  const story = (storyPoints: number, state: WorkItem['state']) =>
    ({ storyPoints, state }) as WorkItem;

  it('counts what is done and what goes back, as the server will', () => {
    const plan = {
      stories: [story(5, 'DONE'), story(3, 'IN_PROGRESS'), story(2, 'IN_REVIEW')],
    } as unknown as SprintPlan;

    expect(expectedOutcome(plan)).toEqual({
      doneStories: 1,
      donePoints: 5,
      returnedStories: 2,
      returnedPoints: 5,
    });
  });

  it('reads the outcome in words', () => {
    expect(
      outcomeLabel({ doneStories: 1, donePoints: 5, returnedStories: 2, returnedPoints: 5 }),
    ).toBe('1 story (5 points) done, 2 stories (5 points) back to the backlog.');
  });
});
