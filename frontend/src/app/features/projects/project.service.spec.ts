import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../environments/environment';
import { Project, ProjectRequest } from './project.model';
import { ProjectService } from './project.service';

const base = `${environment.apiUrl}/projects`;

const project: Project = {
  id: 1,
  name: 'AgileFlow',
  key: 'AGF',
  description: null,
  status: 'PLANNED',
  startDate: null,
  endDate: null,
  teamId: 5,
  teamName: 'Core',
  planningId: 1,
  canManage: true,
  createdAt: '2026-12-01T08:00:00Z',
  updatedAt: '2026-12-01T08:00:00Z',
};

describe('ProjectService', () => {
  let service: ProjectService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ProjectService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('lists projects with status and search filters', () => {
    let result: Project[] = [];
    service.list({ status: 'ACTIVE', search: 'agf' }).subscribe((p) => (result = p));

    const req = http.expectOne((r) => r.url === base);
    expect(req.request.params.get('status')).toBe('ACTIVE');
    expect(req.request.params.get('search')).toBe('agf');
    req.flush([project]);
    expect(result).toEqual([project]);
  });

  it('omits empty filters', () => {
    service.list({ status: null, search: '' }).subscribe();
    const req = http.expectOne((r) => r.url === base);
    expect(req.request.params.keys()).toEqual([]);
    req.flush([]);
  });

  it('gets one project and the stats', () => {
    service.get(1).subscribe();
    service.stats().subscribe();
    http.expectOne(`${base}/1`).flush(project);
    http.expectOne(`${base}/stats`).flush({ total: 0, byStatus: {} });
  });

  it('creates, updates and deletes', () => {
    const body: ProjectRequest = {
      name: 'AgileFlow',
      key: 'AGF',
      description: null,
      status: 'PLANNED',
      startDate: '2026-12-01',
      endDate: null,
      teamId: 5,
    };
    service.create(body).subscribe();
    service.update(1, body).subscribe();
    service.delete(1).subscribe();

    const post = http.expectOne({ method: 'POST', url: base });
    expect(post.request.body).toEqual(body);
    post.flush(project);
    http.expectOne({ method: 'PUT', url: `${base}/1` }).flush(project);
    http.expectOne({ method: 'DELETE', url: `${base}/1` }).flush(null);
  });
});
