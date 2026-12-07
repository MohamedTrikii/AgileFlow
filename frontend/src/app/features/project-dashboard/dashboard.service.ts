import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { ProjectDashboard } from './dashboard.model';

/** API operations for the dashboard of a project (US-23). */
@Injectable({ providedIn: 'root' })
export class ProjectDashboardService {
  private readonly api = inject(ApiService);

  dashboard(projectId: number): Observable<ProjectDashboard> {
    return this.api.get<ProjectDashboard>(`/projects/${projectId}/dashboard`);
  }
}
