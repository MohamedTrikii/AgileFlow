import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { ProjectStatus, statusLabel } from './project.model';

/** Coloured pill showing a project status. */
@Component({
  selector: 'app-status-chip',
  template: `<span class="chip" [attr.data-status]="status()">
    <span class="dot" aria-hidden="true"></span>{{ label() }}
  </span>`,
  styles: `
    .chip {
      --c: var(--af-status-planned);
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 3px 10px;
      border-radius: 999px;
      font-size: 0.75rem;
      font-weight: 600;
      color: var(--c);
      background: color-mix(in srgb, var(--c) 12%, white);
      white-space: nowrap;
    }
    .dot {
      width: 7px;
      height: 7px;
      border-radius: 50%;
      background: var(--c);
    }
    [data-status='ACTIVE'] {
      --c: var(--af-status-active);
    }
    [data-status='ON_HOLD'] {
      --c: var(--af-status-on-hold);
    }
    [data-status='COMPLETED'] {
      --c: var(--af-status-completed);
    }
    [data-status='ARCHIVED'] {
      --c: var(--af-status-archived);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StatusChip {
  readonly status = input.required<ProjectStatus>();
  protected readonly label = computed(() => statusLabel(this.status()));
}
