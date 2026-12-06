import { AbstractControl, ValidationErrors } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { merge } from 'rxjs';

/** Required, and spaces alone do not count (the server trims them away). */
export function notBlank(control: AbstractControl<string>): ValidationErrors | null {
  return control.value.trim() ? null : { required: true };
}

function dates(group: AbstractControl): [Date | null, Date | null] {
  return [group.get('startDate')?.value as Date | null, group.get('endDate')?.value as Date | null];
}

/** The end must be strictly after the start (same rule as the backend). */
export function endAfterStart(group: AbstractControl): ValidationErrors | null {
  const [start, end] = dates(group);
  return start && end && end <= start ? { endAfterStart: true } : null;
}

/** At most `days` days, both dates included (a sprint, US-15). */
export function atMostDays(days: number) {
  return (group: AbstractControl): ValidationErrors | null => {
    const [start, end] = dates(group);
    if (!start || !end) {
      return null;
    }
    const length = Math.round((end.getTime() - start.getTime()) / 86_400_000) + 1;
    return length > days ? { tooLong: { days } } : null;
  };
}

/**
 * The server reports an overlap or a date outside the project or release on one date, but either date can fix
 * it: a change to one date clears the server's message on both, so the form can be sent again. Call from a
 * constructor (it stops with the component).
 */
export function clearServerDateErrorsTogether(start: AbstractControl, end: AbstractControl): void {
  merge(start.valueChanges, end.valueChanges)
    .pipe(takeUntilDestroyed())
    .subscribe(() => {
      for (const control of [start, end]) {
        if (control.hasError('server')) {
          control.updateValueAndValidity({ emitEvent: false });
        }
      }
    });
}
