import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { signal } from '@angular/core';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { Access } from '../../core/auth/access';
import { AccessService } from '../../core/auth/access.service';
import { SESSION_KEY } from '../../core/auth/auth.service';
import { Shell } from './shell';
import { NAV_ITEMS } from './nav-items';

describe('Shell', () => {
  const access = signal<Access>({ admin: true, projectRoles: [] });

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Shell],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        { provide: AccessService, useValue: { access, load: () => of(access()) } },
      ],
    }).compileComponents();
  });

  it('renders every navigation item to an administrator', () => {
    const fixture = TestBed.createComponent(Shell);
    fixture.detectChanges();
    const labels = Array.from(
      (fixture.nativeElement as HTMLElement).querySelectorAll('.nav-label'),
    ).map((el) => el.textContent?.trim());
    expect(labels).toEqual(NAV_ITEMS.map((i) => i.label));
  });

  it('shows disabled items as "coming soon" and not as links', () => {
    const fixture = TestBed.createComponent(Shell);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const disabled = el.querySelectorAll('.nav-item.disabled');
    expect(disabled.length).toBe(NAV_ITEMS.filter((i) => !i.enabled).length);
    disabled.forEach((item) => {
      expect(item.tagName).toBe('SPAN');
      expect(item.getAttribute('aria-disabled')).toBe('true');
      expect(item.textContent).toContain('Soon');
    });
  });

  it('collapses the sidebar to icons on desktop', () => {
    const fixture = TestBed.createComponent(Shell);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    (el.querySelector('.topbar button') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(el.querySelector('.sidebar')?.classList).toContain('compact');
    expect(el.querySelectorAll('.nav-label').length).toBe(0);
  });

  describe('menu by role (US-06)', () => {
    const labels = () => {
      const fixture = TestBed.createComponent(Shell);
      fixture.detectChanges();
      return Array.from((fixture.nativeElement as HTMLElement).querySelectorAll('.nav-label')).map(
        (el) => el.textContent?.trim(),
      );
    };

    afterEach(() => access.set({ admin: true, projectRoles: [] }));

    it('shows Teams but not Users to a project manager', () => {
      access.set({ admin: false, projectRoles: ['PROJECT_MANAGER'] });

      expect(labels()).toContain('Teams');
      expect(labels()).not.toContain('Users');
    });

    it('shows neither Teams nor Users to a developer', () => {
      access.set({ admin: false, projectRoles: ['DEVELOPER'] });

      expect(labels()).not.toContain('Teams');
      expect(labels()).not.toContain('Users');
      expect(labels()).toContain('Projects');
    });
  });

  it('shows the initials of the signed-in user', () => {
    sessionStorage.setItem(
      SESSION_KEY,
      JSON.stringify({
        accessToken: 't',
        expiresAt: Date.now() + 60_000,
        user: { id: 1, email: 'm@agileflow.io', fullName: 'Mohamed Triki', roles: ['ADMIN'] },
      }),
    );
    try {
      const fixture = TestBed.createComponent(Shell);
      fixture.detectChanges();

      expect((fixture.nativeElement as HTMLElement).querySelector('.avatar')?.textContent).toBe(
        'MT',
      );
    } finally {
      sessionStorage.removeItem(SESSION_KEY);
    }
  });
});
