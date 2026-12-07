import { CdkDrag, CdkDragDrop, CdkDropList, CdkDropListGroup } from '@angular/cdk/drag-drop';
import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  OnInit,
  signal,
} from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { errorMessage } from '../../core/api/api-error';
import { EmptyState, ErrorState } from '../../shared/states';
import { initials, TYPE_LABELS, WorkItem, WorkItemState } from '../backlog/backlog.model';
import { LoadBar } from '../planning/load-bar';
import {
  Board,
  BoardCard,
  BoardMove,
  columns,
  columnTitle,
  moveTarget,
  moveTo,
} from './board.model';
import { BoardService } from './board.service';

/**
 * The Kanban board of the project's active sprint (US-20): four columns of story and task cards. The assignee and
 * the backup of a card drag it one column, or move it with its arrows (US-21); the server decides every move.
 */
@Component({
  selector: 'app-board-page',
  imports: [
    CdkDropListGroup,
    CdkDropList,
    CdkDrag,
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatTooltipModule,
    EmptyState,
    ErrorState,
    LoadBar,
  ],
  templateUrl: './board-page.html',
  styleUrl: './board-page.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BoardPage implements OnInit {
  private readonly service = inject(BoardService);

  /** Route parameter `/projects/:id/board`. */
  readonly id = input.required<string>();

  protected readonly board = signal<Board | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  /** A refresh that failed while the board was shown: the board stays, with this message above it. */
  protected readonly refreshError = signal<string | null>(null);
  protected readonly refreshing = signal(false);
  /** A move is on its way to the server: no other move starts meanwhile. */
  protected readonly moving = signal(false);
  /**
   * A refresh or a move is on its way: neither starts while the other runs, so an older board never replaces the
   * one a move answered.
   */
  protected readonly busy = computed(() => this.moving() || this.refreshing());

  protected readonly columns = computed(() => columns(this.board()?.cards ?? []));
  protected readonly initials = initials;
  protected readonly moveTarget = moveTarget;
  protected readonly columnTitle = columnTitle;

  /** A column accepts a card only when one move of its own takes it there. */
  protected readonly canEnter = (drag: CdkDrag<BoardCard>, drop: CdkDropList<WorkItemState>) =>
    moveTo(drag.data, drop.data) !== null;

  protected typeLabel(item: WorkItem): string {
    return TYPE_LABELS[item.type];
  }

  /** A card dropped on another column: the move that takes it there, if any. */
  protected drop(event: CdkDragDrop<WorkItemState, WorkItemState, BoardCard>): void {
    if (event.previousContainer === event.container) {
      return;
    }
    const move = moveTo(event.item.data, event.container.data);
    if (move) {
      this.move(event.item.data, move);
    }
  }

  /**
   * Moves a card one column and shows the board the server answers. A refused move says why, and the board is
   * reloaded so it shows the item where it really is (moved meanwhile by its backup, for instance).
   */
  protected move(card: BoardCard, move: BoardMove): void {
    if (this.busy()) {
      return;
    }
    this.moving.set(true);
    this.refreshError.set(null);
    this.service
      .move(Number(this.id()), card.item.id, move, card.item.state)
      .pipe(finalize(() => this.moving.set(false)))
      .subscribe({
        next: (board) => this.board.set(board),
        error: (err: unknown) => {
          this.refreshError.set(`The card was not moved: ${errorMessage(err)}`);
          this.refreshing.set(true);
          this.service
            .board(Number(this.id()))
            .pipe(finalize(() => this.refreshing.set(false)))
            .subscribe({ next: (board) => this.board.set(board), error: () => undefined });
        },
      });
  }

  ngOnInit(): void {
    this.load();
  }

  /** Reloads the board in place; on failure the board stays as it was, with the reason above it. */
  protected refresh(): void {
    if (this.busy()) {
      return;
    }
    this.refreshing.set(true);
    this.refreshError.set(null);
    this.service
      .board(Number(this.id()))
      .pipe(finalize(() => this.refreshing.set(false)))
      .subscribe({
        next: (board) => this.board.set(board),
        error: (err: unknown) =>
          this.refreshError.set(`The board was not refreshed: ${errorMessage(err)}`),
      });
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.service.board(Number(this.id())).subscribe({
      next: (board) => {
        this.board.set(board);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }
}
