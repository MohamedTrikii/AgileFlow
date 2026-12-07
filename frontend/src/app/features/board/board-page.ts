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
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink } from '@angular/router';
import { filter, finalize, Observable } from 'rxjs';
import { errorMessage } from '../../core/api/api-error';
import { ConfirmDialog, ConfirmDialogData } from '../../shared/confirm-dialog';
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
  openTasksLabel,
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
  private readonly dialog = inject(MatDialog);

  /** Route parameter `/projects/:id/board`. */
  readonly id = input.required<string>();

  protected readonly board = signal<Board | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  /** A refresh that failed while the board was shown: the board stays, with this message above it. */
  protected readonly refreshError = signal<string | null>(null);
  protected readonly refreshing = signal(false);
  /** A move or an accept is on its way to the server: no other change starts meanwhile. */
  protected readonly changing = signal(false);
  /**
   * A refresh or a change is on its way: neither starts while the other runs, so an older board never replaces the
   * one a change answered.
   */
  protected readonly busy = computed(() => this.changing() || this.refreshing());

  protected readonly columns = computed(() => columns(this.board()?.cards ?? []));
  protected readonly initials = initials;
  protected readonly moveTarget = moveTarget;
  protected readonly columnTitle = columnTitle;
  protected readonly openTasksLabel = openTasksLabel;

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
    this.change(
      this.service.move(Number(this.id()), card.item.id, move, card.item.state),
      'The card was not moved',
    );
  }

  /**
   * The product owner accepts a story in review after a confirmation (US-22): Done never changes again. The server
   * checks that all its tasks are Done.
   */
  protected accept(card: BoardCard): void {
    const data: ConfirmDialogData = {
      title: `Accept ${card.item.title}?`,
      message: `The story becomes Done with its ${card.item.storyPoints} points. A Done story never changes again.`,
      confirmLabel: 'Accept',
    };
    this.dialog
      .open<ConfirmDialog, ConfirmDialogData, boolean>(ConfirmDialog, { data, width: '420px' })
      .afterClosed()
      .pipe(filter((confirmed) => confirmed === true))
      .subscribe(() =>
        this.change(
          this.service.accept(Number(this.id()), card.item.id),
          `${card.item.title} was not accepted`,
        ),
      );
  }

  /** Sends a change and shows the board the server answers; a refusal says why and reloads the board. */
  private change(request: Observable<Board>, failure: string): void {
    if (this.busy()) {
      return;
    }
    this.changing.set(true);
    this.refreshError.set(null);
    request.pipe(finalize(() => this.changing.set(false))).subscribe({
      next: (board) => this.board.set(board),
      error: (err: unknown) => {
        this.refreshError.set(`${failure}: ${errorMessage(err)}`);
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
