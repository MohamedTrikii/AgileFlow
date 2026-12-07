import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { ProjectDashboard } from './dashboard.model';
import { ProjectDashboardService } from './dashboard.service';
import { ProjectDashboardPage } from './project-dashboard-page';

function dashboard(change: Partial<ProjectDashboard> = {}): ProjectDashboard {
  return {
    projectId: 7,
    projectKey: 'AGF',
    projectName: 'AgileFlow',
    today: '2027-01-07',
    sprint: {
      id: 1,
      releaseId: 3,
      name: 'Sprint 1',
      goal: null,
      startDate: '2027-01-04',
      endDate: '2027-01-13',
      capacity: 30,
      state: 'ACTIVE',
      load: 10,
    },
    progress: { donePoints: 3, totalPoints: 10, doneStories: 1, totalStories: 3 },
    burndown: [
      { date: '2027-01-04', remaining: 10, ideal: 10 },
      { date: '2027-01-05', remaining: 7, ideal: 8.9 },
      { date: '2027-01-06', remaining: 7, ideal: 7.8 },
      { date: '2027-01-07', remaining: 7, ideal: 6.7 },
      { date: '2027-01-08', remaining: null, ideal: 5.6 },
    ],
    byState: { TO_DO: 1, IN_PROGRESS: 2, IN_REVIEW: 0, DONE: 1 },
    lateItems: 0,
    ...change,
  };
}

describe('ProjectDashboardPage', () => {
  const service = { dashboard: vi.fn() };

  beforeEach(async () => {
    vi.resetAllMocks();
    await TestBed.configureTestingModule({
      imports: [ProjectDashboardPage],
      providers: [provideRouter([]), { provide: ProjectDashboardService, useValue: service }],
    }).compileComponents();
  });

  function render() {
    const fixture = TestBed.createComponent(ProjectDashboardPage);
    fixture.componentRef.setInput('id', '7');
    fixture.detectChanges();
    return { fixture, el: fixture.nativeElement as HTMLElement };
  }

  it('shows the sprint, its progress and nothing late', () => {
    service.dashboard.mockReturnValue(of(dashboard()));
    const { el } = render();

    expect(service.dashboard).toHaveBeenCalledWith(7);
    expect(el.textContent).toContain('Dashboard · AGF');
    expect(el.textContent).toContain('Sprint 1 (active)');
    const progress = el.querySelector('[data-tile="progress"]') as HTMLElement;
    expect(progress.textContent).toContain('3 of 10 pts');
    expect(progress.textContent).toContain('30% · 1 of 3 stories done');
    expect(progress.querySelector('[role="meter"]')?.getAttribute('aria-valuetext')).toBe(
      '30% of the points done',
    );
    expect(el.querySelector('[data-tile="late"]')?.textContent).toContain('Nothing late');
  });

  it('warns about late items', () => {
    service.dashboard.mockReturnValue(of(dashboard({ lateItems: 2 })));
    const { el } = render();

    const late = el.querySelector('[data-tile="late"]') as HTMLElement;
    expect(late.querySelector('.hero')?.textContent).toContain('2');
    expect(late.querySelector('mat-icon')?.textContent).toContain('warning');
    expect(late.textContent).toContain("Not Done after the sprint's end date");
  });

  it('draws the burndown with a legend and labels where the actual line ends', () => {
    service.dashboard.mockReturnValue(of(dashboard()));
    const { el } = render();

    expect(el.querySelector('path.actual')?.getAttribute('d')).toMatch(/^M.* L.* L.* L/);
    expect(el.querySelector('path.ideal')).not.toBeNull();
    expect(el.querySelector('.legend')?.textContent).toContain('Remaining points');
    expect(el.querySelector('.legend')?.textContent).toContain('Ideal');
    expect(el.querySelector('.end-label')?.textContent?.trim()).toBe('7 pts');
  });

  it('reads each day from the keyboard in a tooltip', () => {
    service.dashboard.mockReturnValue(of(dashboard()));
    const { fixture, el } = render();
    const svg = el.querySelector('svg') as SVGSVGElement;

    svg.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowRight' }));
    svg.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowRight' }));
    fixture.detectChanges();

    const tooltip = el.querySelector('.tooltip') as HTMLElement;
    expect(tooltip.textContent).toContain('Remaining 7');
    expect(tooltip.textContent).toContain('Ideal 8.9');
  });

  it('shows the burndown as a table on demand', () => {
    service.dashboard.mockReturnValue(of(dashboard()));
    const { fixture, el } = render();

    (el.querySelector('[data-action="toggle-table"]') as HTMLButtonElement).click();
    fixture.detectChanges();

    const rows = el.querySelectorAll('.burndown-table tbody tr');
    expect(rows).toHaveLength(5);
    expect(rows[1].textContent).toContain('7');
    expect(rows[4].textContent).toContain('—');
    expect(el.querySelector('svg')).toBeNull();
  });

  it('counts the items per board column', () => {
    service.dashboard.mockReturnValue(of(dashboard()));
    const { el } = render();

    const rows = Array.from(el.querySelectorAll('[data-panel="states"] li')).map((li) =>
      Array.from(li.children)
        .map((cell) => cell.textContent?.trim())
        .filter(Boolean)
        .join(' '),
    );
    expect(rows).toEqual(['To do 1', 'In progress 2', 'In review 0', 'Done 1']);
  });

  it('without any sprint, says so and links to the planning', () => {
    service.dashboard.mockReturnValue(of(dashboard({ sprint: null, burndown: [], lateItems: 0 })));
    const { el } = render();

    expect(el.textContent).toContain('No sprint yet');
    expect(el.querySelector('.chart')).toBeNull();
    expect(el.querySelector('[data-panel]')).toBeNull();
    expect(el.querySelector('a[href="/projects/7/planning"]')).not.toBeNull();
  });

  it('shows the error with a retry', () => {
    service.dashboard.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
    const { el } = render();

    expect(el.textContent).toContain('Could not load the dashboard');
  });
});
