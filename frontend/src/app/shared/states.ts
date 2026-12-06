import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';

/** Error message with a retry button. */
@Component({
  selector: 'app-error-state',
  imports: [MatButtonModule, MatIconModule],
  template: `
    <div class="state" role="alert">
      <span class="icon error"><mat-icon>cloud_off</mat-icon></span>
      <h2>{{ title() }}</h2>
      <p>{{ message() }}</p>
      <button mat-stroked-button type="button" (click)="retry.emit()">
        <mat-icon>refresh</mat-icon> Try again
      </button>
    </div>
  `,
  styleUrl: './states.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ErrorState {
  readonly title = input('Could not load the data');
  readonly message = input.required<string>();
  readonly retry = output();
}

/** Empty list illustration with a call to action (projected content). */
@Component({
  selector: 'app-empty-state',
  template: `
    <div class="state">
      <svg class="illustration" viewBox="0 0 160 120" aria-hidden="true">
        <rect x="18" y="26" width="124" height="80" rx="14" fill="var(--af-primary-soft)" />
        <rect x="34" y="14" width="92" height="20" rx="8" fill="#fff" stroke="var(--af-border)" />
        <rect x="34" y="48" width="58" height="8" rx="4" fill="var(--af-primary)" opacity=".35" />
        <rect x="34" y="64" width="92" height="8" rx="4" fill="var(--af-primary)" opacity=".18" />
        <rect x="34" y="80" width="74" height="8" rx="4" fill="var(--af-primary)" opacity=".18" />
        <circle cx="128" cy="92" r="16" fill="var(--af-accent)" />
        <path d="M128 85v14M121 92h14" stroke="#fff" stroke-width="3" stroke-linecap="round" />
      </svg>
      <h2>{{ title() }}</h2>
      <p>{{ message() }}</p>
      <ng-content />
    </div>
  `,
  styleUrl: './states.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EmptyState {
  readonly title = input.required<string>();
  readonly message = input('');
}
