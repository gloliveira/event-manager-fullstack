import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatDialog } from '@angular/material/dialog';
import { MatDividerModule } from '@angular/material/divider';
import { MatIconModule } from '@angular/material/icon';
import { Router, RouterLink } from '@angular/router';
import { filter, finalize, switchMap } from 'rxjs';

import { ApiError, Event } from '../../../../core/models';
import { EventService } from '../../../../core/services/event.service';
import { NotificationService } from '../../../../core/services/notification.service';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { EmptyStateComponent } from '../../../../shared/components/empty-state/empty-state.component';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { isPast } from '../../utils/date-time.utils';

/**
 * Detalhes de um evento (`/events/:id`), incluindo dados de auditoria (`createdAt`/`updatedAt`)
 * e ações de editar e excluir (com confirmação). IDs inválidos ou eventos removidos exibem um
 * estado de "não encontrado" em vez de quebrar a tela.
 */
@Component({
  selector: 'app-event-detail',
  imports: [
    DatePipe,
    RouterLink,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatChipsModule,
    MatDividerModule,
    LoadingSpinnerComponent,
    EmptyStateComponent,
  ],
  templateUrl: './event-detail.component.html',
  styleUrl: './event-detail.component.scss',
})
export class EventDetailComponent implements OnInit {
  private readonly eventService = inject(EventService);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly notification = inject(NotificationService);

  /** Preenchido automaticamente pelo router (withComponentInputBinding) na rota /events/:id. */
  readonly id = input.required<string>();

  readonly event = signal<Event | null>(null);
  readonly loading = signal(true);
  readonly error = signal<ApiError | null>(null);
  readonly deleting = signal(false);

  readonly isPast = isPast;

  ngOnInit(): void {
    const id = Number(this.id());
    if (!Number.isInteger(id) || id <= 0) {
      this.loading.set(false);
      this.error.set({
        timestamp: new Date().toISOString(),
        status: 404,
        error: 'Not Found',
        message: 'Identificador de evento inválido.',
      });
      return;
    }
    this.eventService
      .getById(id)
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (event) => this.event.set(event),
        error: (err: ApiError) => this.error.set(err),
      });
  }

  confirmDelete(event: Event): void {
    ConfirmDialogComponent.open(this.dialog, {
      title: 'Excluir evento',
      message: `Tem certeza que deseja excluir o evento "${event.title}"?`,
      confirmText: 'Excluir',
    })
      .pipe(
        filter(Boolean),
        switchMap(() => {
          this.deleting.set(true);
          return this.eventService.delete(event.id).pipe(finalize(() => this.deleting.set(false)));
        }),
      )
      .subscribe({
        next: () => {
          this.notification.success(`Evento "${event.title}" excluído com sucesso.`);
          this.router.navigate(['/events']);
        },
        error: (err: ApiError) => {
          if (err.status === 404) {
            this.error.set(err);
          }
          this.notification.error(err.message);
        },
      });
  }
}
