import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { Shell } from './shell';
import { NAV_ITEMS } from './nav-items';

describe('Shell', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Shell],
      providers: [provideRouter([]), provideHttpClient()],
    }).compileComponents();
  });

  it('renders every navigation item', () => {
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
});
