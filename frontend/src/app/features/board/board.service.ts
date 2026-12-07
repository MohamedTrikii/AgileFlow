import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { Board, BoardMove } from './board.model';
import { WorkItemState } from '../backlog/backlog.model';

/** API operations for the Kanban board of a project (US-20), its moves (US-21) and accepting a story (US-22). */
@Injectable({ providedIn: 'root' })
export class BoardService {
  private readonly api = inject(ApiService);

  board(projectId: number): Observable<Board> {
    return this.api.get<Board>(`/projects/${projectId}/board`);
  }

  /** Moves a card one column; `from` is its column on this board. Answers the board after the move. */
  move(projectId: number, itemId: number, move: BoardMove, from: WorkItemState): Observable<Board> {
    return this.api.post<Board>(`/projects/${projectId}/board/items/${itemId}/${move}`, { from });
  }

  /** The product owner accepts a story in review (US-22). Answers the board after the accept. */
  accept(projectId: number, itemId: number): Observable<Board> {
    return this.api.post<Board>(`/projects/${projectId}/board/items/${itemId}/accept`, {});
  }
}
