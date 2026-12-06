import { addRelease, Release, weeksLabel } from './planning.model';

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
});
