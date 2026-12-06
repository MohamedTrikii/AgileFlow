import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { Backlog, CreateWorkItemPayload, UpdateWorkItemPayload, WorkItem } from './backlog.model';

/** API operations for a project's backlog (US-07). */
@Injectable({ providedIn: 'root' })
export class BacklogService {
  private readonly api = inject(ApiService);

  backlog(projectId: number): Observable<Backlog> {
    return this.api.get<Backlog>(`/projects/${projectId}/backlog`);
  }

  create(projectId: number, payload: CreateWorkItemPayload): Observable<WorkItem> {
    return this.api.post<WorkItem>(`/projects/${projectId}/work-items`, payload);
  }

  update(projectId: number, id: number, payload: UpdateWorkItemPayload): Observable<WorkItem> {
    return this.api.put<WorkItem>(`/projects/${projectId}/work-items/${id}`, payload);
  }
}
