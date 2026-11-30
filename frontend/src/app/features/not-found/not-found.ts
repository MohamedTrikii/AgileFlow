import { ChangeDetectionStrategy, Component } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  imports: [MatButtonModule, RouterLink],
  template: `
    <section class="flex flex-col items-center py-20 text-center">
      <p class="m-0 text-6xl font-extrabold text-[var(--af-primary)]">404</p>
      <h1 class="mt-4 mb-2 text-2xl font-semibold">Page not found</h1>
      <p class="mt-0 mb-6 text-[var(--af-muted)]">The page you are looking for does not exist.</p>
      <a mat-flat-button routerLink="/">Back to the dashboard</a>
    </section>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NotFound {}
