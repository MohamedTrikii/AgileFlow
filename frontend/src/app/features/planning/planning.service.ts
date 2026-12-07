import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import {
  CreateReleasePayload,
  CreateSprintPayload,
  Planning,
  Release,
  Sprint,
  SprintClose,
  SprintPlan,
} from './planning.model';

/** API operations for a project's planning (US-14 to US-18). */
@Injectable({ providedIn: 'root' })
export class PlanningService {
  private readonly api = inject(ApiService);

  planning(projectId: number): Observable<Planning> {
    return this.api.get<Planning>(`/projects/${projectId}/planning`);
  }

  createRelease(projectId: number, payload: CreateReleasePayload): Observable<Release> {
    return this.api.post<Release>(`/projects/${projectId}/releases`, payload);
  }

  /** A planned sprint in a release of the project (US-15). */
  createSprint(
    projectId: number,
    releaseId: number,
    payload: CreateSprintPayload,
  ): Observable<Sprint> {
    return this.api.post<Sprint>(`/projects/${projectId}/releases/${releaseId}/sprints`, payload);
  }

  /** A sprint with its stories and the Ready stories that may join them (US-16). */
  sprint(projectId: number, sprintId: number): Observable<SprintPlan> {
    return this.api.get<SprintPlan>(`/projects/${projectId}/sprints/${sprintId}`);
  }

  /** Plans a Ready story in the sprint; its tasks follow it (US-16). */
  planItem(projectId: number, sprintId: number, workItemId: number): Observable<SprintPlan> {
    return this.api.post<SprintPlan>(`/projects/${projectId}/sprints/${sprintId}/items`, {
      workItemId,
    });
  }

  /** Takes a story out of the sprint, back to Ready (US-16). */
  unplanItem(projectId: number, sprintId: number, workItemId: number): Observable<SprintPlan> {
    return this.api.delete<SprintPlan>(
      `/projects/${projectId}/sprints/${sprintId}/items/${workItemId}`,
    );
  }

  /** Starts a planned sprint within its capacity (US-17). */
  startSprint(projectId: number, sprintId: number): Observable<SprintPlan> {
    return this.api.post<SprintPlan>(`/projects/${projectId}/sprints/${sprintId}/start`, null);
  }

  /** Closes the active sprint; its unfinished items go back to the backlog (US-18). */
  closeSprint(projectId: number, sprintId: number): Observable<SprintClose> {
    return this.api.post<SprintClose>(`/projects/${projectId}/sprints/${sprintId}/close`, null);
  }
}
