import { ChangeDetectionStrategy, Component } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

/** Landing page. Real project figures arrive with the project module (US-05). */
@Component({
  selector: 'app-dashboard',
  imports: [MatIconModule],
  template: `
    <section class="page-header">
      <h1>Dashboard</h1>
      <p>Welcome to AgileFlow — plan, track and deliver your projects with Scrum.</p>
    </section>

    <section class="rounded-2xl border border-[var(--af-border)] bg-white p-6 sm:p-8">
      <div class="flex items-start gap-4">
        <span class="intro-icon"><mat-icon>rocket_launch</mat-icon></span>
        <div>
          <h2 class="m-0 text-lg font-semibold">The workspace is ready</h2>
          <p class="mt-1 mb-0 text-[var(--af-muted)]">
            Modules are switched on in the sidebar as they are delivered, sprint after sprint.
          </p>
        </div>
      </div>
    </section>
  `,
  styles: `
    .intro-icon {
      display: inline-grid;
      place-items: center;
      flex: none;
      width: 48px;
      height: 48px;
      border-radius: 14px;
      background: var(--af-primary-soft);
      color: var(--af-primary);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Dashboard {}
