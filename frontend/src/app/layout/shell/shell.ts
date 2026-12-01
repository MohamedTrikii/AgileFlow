import { BreakpointObserver } from '@angular/cdk/layout';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { NAV_ITEMS } from './nav-items';

/** App layout: collapsible sidebar on desktop, drawer on mobile, header, routed content. */
@Component({
  selector: 'app-shell',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatSidenavModule,
    MatButtonModule,
    MatIconModule,
    MatTooltipModule,
  ],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Shell {
  private readonly auth = inject(AuthService);

  protected readonly navItems = NAV_ITEMS;
  protected readonly user = this.auth.user;

  protected readonly isMobile = toSignal(
    inject(BreakpointObserver)
      .observe('(max-width: 959.98px)')
      .pipe(map((state) => state.matches)),
    { initialValue: false },
  );

  /** Desktop: icon-only sidebar. */
  protected readonly collapsed = signal(false);
  /** Mobile: drawer open. */
  protected readonly drawerOpen = signal(false);

  protected readonly sidebarOpened = computed(() => (this.isMobile() ? this.drawerOpen() : true));
  protected readonly compact = computed(() => this.collapsed() && !this.isMobile());

  protected toggleSidebar(): void {
    if (this.isMobile()) {
      this.drawerOpen.update((open) => !open);
    } else {
      this.collapsed.update((c) => !c);
    }
  }

  protected closeDrawer(): void {
    this.drawerOpen.set(false);
  }

  protected logout(): void {
    this.auth.logout();
  }

  /** "Mohamed Triki" → "MT". */
  protected initials(fullName: string): string {
    return fullName
      .split(/s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((part) => part[0].toUpperCase())
      .join('');
  }
}
