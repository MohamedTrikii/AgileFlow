import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { Project, ProjectFilter, ProjectRequest, ProjectStats } from './project.model';

/** API operations for projects (US-05). */
@Injectable({ providedIn: 'root' })
export class ProjectService {
  private readonly api = inject(ApiService);

  list(filter: ProjectFilter = {}): Observable<Project[]> {
    return this.api.get<Project[]>('/projects', { status: filter.status, search: filter.search });
  }

  get(id: number): Observable<Project> {
    return this.api.get<Project>(`/projects/${id}`);
  }

  stats(): Observable<ProjectStats> {
    return this.api.get<ProjectStats>('/projects/stats');
  }

  create(request: ProjectRequest): Observable<Project> {
    return this.api.post<Project>('/projects', request);
  }

  update(id: number, request: ProjectRequest): Observable<Project> {
    return this.api.put<Project>(`/projects/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.api.delete(`/projects/${id}`);
  }
}
