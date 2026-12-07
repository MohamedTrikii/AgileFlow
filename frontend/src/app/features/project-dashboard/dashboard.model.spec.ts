import {
  BurndownDay,
  burndownGeometry,
  ChartFrame,
  percentDone,
  tickStep,
} from './dashboard.model';

const frame: ChartFrame = { width: 100, height: 100, left: 0, right: 0, top: 0, bottom: 0 };

const days: BurndownDay[] = [
  { date: '2027-01-04', remaining: 10, ideal: 10 },
  { date: '2027-01-05', remaining: 7, ideal: 5 },
  { date: '2027-01-06', remaining: null, ideal: 0 },
];

describe('percentDone', () => {
  it('rounds the done share of the points, 0 for an empty sprint', () => {
    expect(percentDone({ donePoints: 3, totalPoints: 10, doneStories: 1, totalStories: 3 })).toBe(
      30,
    );
    expect(percentDone({ donePoints: 1, totalPoints: 3, doneStories: 1, totalStories: 2 })).toBe(
      33,
    );
    expect(percentDone({ donePoints: 0, totalPoints: 0, doneStories: 0, totalStories: 0 })).toBe(0);
  });
});

describe('tickStep', () => {
  it('gives a round step for about four gridlines', () => {
    expect(tickStep(3)).toBe(1);
    expect(tickStep(10)).toBe(5);
    expect(tickStep(30)).toBe(10);
    expect(tickStep(45)).toBe(20);
  });
});

describe('burndownGeometry', () => {
  it('spreads the days across the width, 0 at the baseline and the top value at the top', () => {
    const geometry = burndownGeometry(days, frame);

    expect(geometry.days.map((d) => d.x)).toEqual([0, 50, 100]);
    expect(geometry.days[0].actual).toEqual({ x: 0, y: 0 });
    expect(geometry.days[2].ideal).toEqual({ x: 100, y: 100 });
    expect(geometry.yTicks.map((t) => t.value)).toEqual([0, 5, 10]);
  });

  it('draws the actual line only up to today and labels its last point', () => {
    const geometry = burndownGeometry(days, frame);

    expect(geometry.actual).toBe('M0,0 L50,30');
    expect(geometry.ideal).toBe('M0,0 L50,50 L100,100');
    expect(geometry.days[2].actual).toBeNull();
    expect(geometry.lastActual).toEqual({ x: 50, y: 30, value: 7 });
  });

  it('draws nothing without days', () => {
    const geometry = burndownGeometry([], frame);

    expect(geometry.actual).toBe('');
    expect(geometry.days).toEqual([]);
    expect(geometry.lastActual).toBeNull();
  });
});
