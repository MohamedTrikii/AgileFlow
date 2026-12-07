import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { loadGauge } from './planning.model';

/** Σ story points of a sprint against its capacity (US-16); red once over it. */
@Component({
  selector: 'app-load-bar',
  template: `
    <div class="load" [class.over]="gauge().over">
      <div class="label">
        <span
          ><strong>{{ load() }}</strong> / {{ capacity() }} pts</span
        >
        <span class="hint">
          @if (gauge().over) {
            {{ -gauge().remaining }} pts over capacity
          } @else {
            {{ gauge().remaining }} pts left
          }
        </span>
      </div>
      <div
        class="track"
        role="meter"
        aria-label="Load against capacity"
        [attr.aria-valuenow]="load()"
        aria-valuemin="0"
        [attr.aria-valuemax]="capacity()"
        [attr.aria-valuetext]="load() + ' of ' + capacity() + ' story points'"
      >
        <div class="fill" [style.width.%]="gauge().percent"></div>
      </div>
    </div>
  `,
  styles: `
    .load {
      display: grid;
      gap: 0.35rem;
      min-width: 220px;
    }
    .label {
      display: flex;
      justify-content: space-between;
      gap: 1rem;
      font-size: 0.875rem;
    }
    .hint {
      color: var(--af-muted);
    }
    .track {
      height: 8px;
      border-radius: 999px;
      background: var(--af-bg);
      border: 1px solid var(--af-border);
      overflow: hidden;
    }
    .fill {
      height: 100%;
      border-radius: inherit;
      background: var(--af-primary);
    }
    .over .fill {
      background: var(--af-danger);
    }
    .over .hint {
      color: var(--af-danger);
      font-weight: 600;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoadBar {
  readonly load = input.required<number>();
  readonly capacity = input.required<number>();
  protected readonly gauge = computed(() => loadGauge(this.load(), this.capacity()));
}
