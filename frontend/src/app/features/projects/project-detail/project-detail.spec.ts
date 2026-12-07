import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { Project } from '../project.model';
import { ProjectService } from '../project.service';
import { ProjectDetail } from './project-detail';

function project(canManage: boolean): Project {
  return {
    id: 7,
    name: 'AgileFlow',
    key: 'AGF',
    description: null,
    status: 'PLANNED',
    startDate: null,
    endDate: null,
    teamId: 5,
    teamName: 'Core',
    planningId: 3,
    canManage,
    createdAt: '2026-12-01T08:00:00Z',
    updatedAt: '2026-12-01T08:00:00Z',
  };
}

describe('ProjectDetail', () => {
  const service = { get: vi.fn(), delete: vi.fn() };

  beforeEach(async () => {
    vi.resetAllMocks();
    await TestBed.configureTestingModule({
      imports: [ProjectDetail],
      providers: [provideRouter([]), { provide: ProjectService, useValue: service }],
    }).compileComponents();
  });

  function render(p: Project): HTMLElement {
    service.get.mockReturnValue(of(p));
    const fixture = TestBed.createComponent(ProjectDetail);
    fixture.componentRef.setInput('id', String(p.id));
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('shows the team and the edit and delete actions to someone who manages the project', () => {
    const el = render(project(true));

    expect(el.textContent).toContain('Core');
    expect(el.querySelector('[data-action="edit"]')).not.toBeNull();
    expect(el.querySelector('[data-action="delete"]')).not.toBeNull();
  });

  it('hides the edit and delete actions from a team member who does not manage it', () => {
    const el = render(project(false));

    expect(el.textContent).toContain('AgileFlow');
    expect(el.querySelector('[data-action="edit"]')).toBeNull();
    expect(el.querySelector('[data-action="delete"]')).toBeNull();
    expect(el.textContent).toContain('Backlog');
  });

  it('links every member to the planning of the project (US-14)', () => {
    const el = render(project(false));

    expect(el.querySelector('[data-action="planning"]')?.getAttribute('href')).toBe(
      '/projects/7/planning',
    );
  });
});
