import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '../../core/api/api.service';
import { Board, BoardMove } from './board.model';
import { WorkItemState } from '../backlog/backlog.model';

/** API operations for the Kanban board of a project (US-20) and its moves (US-21). */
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
}
