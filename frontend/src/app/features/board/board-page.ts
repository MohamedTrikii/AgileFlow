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
import { initials, TYPE_LABELS, WorkItem } from '../backlog/backlog.model';
import { LoadBar } from '../planning/load-bar';
import { Board, columns } from './board.model';
import { BoardService } from './board.service';

/** The Kanban board of the project's active sprint (US-20): four columns of story and task cards. */
@Component({
  selector: 'app-board-page',
  imports: [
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

  protected readonly columns = computed(() => columns(this.board()?.cards ?? []));
  protected readonly initials = initials;

  protected typeLabel(item: WorkItem): string {
    return TYPE_LABELS[item.type];
  }

  ngOnInit(): void {
    this.load();
  }

  /** Reloads the board in place; on failure the board stays as it was, with the reason above it. */
  protected refresh(): void {
    if (this.refreshing()) {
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
