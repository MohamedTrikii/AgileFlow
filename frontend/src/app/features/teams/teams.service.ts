import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import {
  AddTeamMemberPayload,
  CreateTeamPayload,
  MemberCandidate,
  ProjectRole,
  TeamDetail,
  TeamMemberItem,
  TeamSummary,
} from './teams.model';

/** API operations for teams and team membership / project roles (US-03, US-04). */
@Injectable({ providedIn: 'root' })
export class TeamsService {
  private readonly api = inject(ApiService);

  list(): Observable<TeamSummary[]> {
    return this.api.get<TeamSummary[]>('/teams');
  }

  get(teamId: number): Observable<TeamDetail> {
    return this.api.get<TeamDetail>(`/teams/${teamId}`);
  }

  create(payload: CreateTeamPayload): Observable<TeamDetail> {
    return this.api.post<TeamDetail>('/teams', payload);
  }

  listAvailableUsers(teamId: number): Observable<MemberCandidate[]> {
    return this.api.get<MemberCandidate[]>(`/teams/${teamId}/available-users`);
  }

  addMember(teamId: number, payload: AddTeamMemberPayload): Observable<TeamMemberItem> {
    return this.api.post<TeamMemberItem>(`/teams/${teamId}/members`, payload);
  }

  changeMemberRole(
    teamId: number,
    userId: number,
    projectRole: ProjectRole,
  ): Observable<TeamMemberItem> {
    return this.api.patch<TeamMemberItem>(`/teams/${teamId}/members/${userId}/role`, {
      projectRole,
    });
  }

  removeMember(teamId: number, userId: number): Observable<void> {
    return this.api.delete(`/teams/${teamId}/members/${userId}`);
  }
}
