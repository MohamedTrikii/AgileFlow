import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import {
  AssignmentPayload,
  Backlog,
  CreateWorkItemPayload,
  UpdateWorkItemPayload,
  WorkItem,
} from './backlog.model';

/** API operations for a project's backlog (US-07, US-11). */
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

  /** New → Ready for a story meeting the Definition of Ready (US-13). */
  markReady(projectId: number, id: number): Observable<WorkItem> {
    return this.api.post<WorkItem>(`/projects/${projectId}/work-items/${id}/ready`, null);
  }

  /** Ready → New (US-13). */
  backToNew(projectId: number, id: number): Observable<WorkItem> {
    return this.api.post<WorkItem>(`/projects/${projectId}/work-items/${id}/back-to-new`, null);
  }

  /** Gives a story or a task its assignee and backup, replacing the previous pair (US-19). */
  assign(projectId: number, id: number, payload: AssignmentPayload): Observable<WorkItem> {
    return this.api.put<WorkItem>(`/projects/${projectId}/work-items/${id}/assignment`, payload);
  }

  /** Moves an item among its siblings; answers the whole group in its new order (US-11). */
  move(projectId: number, id: number, rank: number): Observable<WorkItem[]> {
    return this.api.patch<WorkItem[]>(`/projects/${projectId}/work-items/${id}/rank`, { rank });
  }
}
