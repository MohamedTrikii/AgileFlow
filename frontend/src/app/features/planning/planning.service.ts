import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import {
  CreateReleasePayload,
  CreateSprintPayload,
  Planning,
  Release,
  Sprint,
} from './planning.model';

/** API operations for a project's planning (US-14, US-15). */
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
}
