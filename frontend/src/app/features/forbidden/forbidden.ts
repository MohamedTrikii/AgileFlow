import { ChangeDetectionStrategy, Component } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';

/** Shown when the user's role does not open the page asked for (US-06). */
@Component({
  selector: 'app-forbidden',
  imports: [MatButtonModule, RouterLink],
  template: `
    <section class="flex flex-col items-center py-20 text-center">
      <p class="m-0 text-6xl font-extrabold text-[var(--af-primary)]">403</p>
      <h1 class="mt-4 mb-2 text-2xl font-semibold">Access denied</h1>
      <p class="mt-0 mb-6 text-[var(--af-muted)]">
        Your role does not give access to this page. Ask an administrator if you need it.
      </p>
      <a mat-flat-button routerLink="/">Back to the dashboard</a>
    </section>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Forbidden {}
