import { FormControl, FormGroup } from '@angular/forms';
import { atMostDays, endAfterStart, notBlank } from './planning-forms';

function dates(start: Date | null, end: Date | null) {
  return new FormGroup({
    startDate: new FormControl<Date | null>(start),
    endDate: new FormControl<Date | null>(end),
  });
}

describe('planning form checks', () => {
  it('refuses a name of spaces only', () => {
    expect(notBlank(new FormControl('   ', { nonNullable: true }))).toEqual({ required: true });
    expect(notBlank(new FormControl(' R1 ', { nonNullable: true }))).toBeNull();
  });

  it('wants the end strictly after the start', () => {
    expect(endAfterStart(dates(new Date(2027, 0, 4), new Date(2027, 0, 4)))).toEqual({
      endAfterStart: true,
    });
    expect(endAfterStart(dates(new Date(2027, 0, 4), new Date(2027, 0, 5)))).toBeNull();
    expect(endAfterStart(dates(null, new Date(2027, 0, 5)))).toBeNull();
  });

  it('counts both dates in the length', () => {
    const fourWeeks = atMostDays(28);

    expect(fourWeeks(dates(new Date(2027, 0, 4), new Date(2027, 0, 31)))).toBeNull();
    expect(fourWeeks(dates(new Date(2027, 0, 4), new Date(2027, 1, 1)))).toEqual({
      tooLong: { days: 28 },
    });
    expect(fourWeeks(dates(new Date(2027, 0, 4), null))).toBeNull();
  });

  it('is not fooled by a daylight saving change', () => {
    // Europe moves its clocks on the last Sunday of March: 28 calendar days stay 28.
    expect(atMostDays(28)(dates(new Date(2027, 2, 15), new Date(2027, 3, 11)))).toBeNull();
  });
});
