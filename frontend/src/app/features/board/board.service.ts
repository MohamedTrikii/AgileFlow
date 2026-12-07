import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { Board } from './board.model';

/** API operations for the Kanban board of a project (US-20). */
@Injectable({ providedIn: 'root' })
export class BoardService {
  private readonly api = inject(ApiService);

  board(projectId: number): Observable<Board> {
    return this.api.get<Board>(`/projects/${projectId}/board`);
  }
}
