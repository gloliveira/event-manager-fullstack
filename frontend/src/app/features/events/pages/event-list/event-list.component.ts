import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSortModule, Sort, SortDirection } from '@angular/material/sort';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { ActivatedRoute, ParamMap, Router, RouterLink } from '@angular/router';
import { BehaviorSubject, catchError, combineLatest, filter, map, of, switchMap, tap } from 'rxjs';

import { ApiError, Event, PageQuery } from '../../../../core/models';
import { EventService } from '../../../../core/services/event.service';
import { NotificationService } from '../../../../core/services/notification.service';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { EmptyStateComponent } from '../../../../shared/components/empty-state/empty-state.component';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { isPast } from '../../utils/date-time.utils';

const DEFAULT_SORT = 'eventDateTime,asc';
const SORTABLE_FIELDS = ['title', 'eventDateTime', 'location', 'createdAt'];
const PAGE_SIZE_OPTIONS = [5, 10, 20, 50];

/**
 * Listagem paginada de eventos (`/events`).
 *
 * **Fonte da verdade na URL:** página, tamanho e ordenação ficam nos query params
 * (`?page=1&size=20&sort=title,asc`). Mudanças no paginador/ordenação apenas navegam; a
 * subscription em `queryParamMap` dispara a busca. Assim, F5, voltar do detalhe e compartilhar o link
 * preservam o estado.
 *
 * O `switchMap` cancela requisições anteriores se o usuário trocar de página rapidamente,
 * evitando respostas fora de ordem.
 */
@Component({
  selector: 'app-event-list',
  imports: [
    DatePipe,
    RouterLink,
    MatTableModule,
    MatPaginatorModule,
    MatSortModule,
    MatButtonModule,
    MatIconModule,
    MatTooltipModule,
    MatCardModule,
    MatChipsModule,
    LoadingSpinnerComponent,
    EmptyStateComponent,
  ],
  templateUrl: './event-list.component.html',
  styleUrl: './event-list.component.scss',
})
export class EventListComponent {
  private readonly eventService = inject(EventService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly dialog = inject(MatDialog);
  private readonly notification = inject(NotificationService);
  private readonly refresh$ = new BehaviorSubject<void>(undefined);

  readonly displayedColumns = ['title', 'eventDateTime', 'location', 'actions'];
  readonly pageSizeOptions = PAGE_SIZE_OPTIONS;

  readonly events = signal<Event[]>([]);
  readonly totalElements = signal(0);
  readonly query = signal<PageQuery>({ page: 0, size: 10, sort: DEFAULT_SORT });
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  readonly sortActive = computed(() => (this.query().sort ?? DEFAULT_SORT).split(',')[0]);
  readonly sortDirection = computed(
    () => ((this.query().sort ?? DEFAULT_SORT).split(',')[1] ?? 'asc') as SortDirection,
  );

  readonly isPast = isPast;

  constructor() {
    combineLatest([this.route.queryParamMap, this.refresh$])
      .pipe(
        map(([params]) => this.toQuery(params)),
        tap((query) => {
          this.query.set(query);
          this.loading.set(true);
          this.error.set(null);
        }),
        switchMap((query) =>
          this.eventService.list(query).pipe(
            catchError((err: ApiError) => {
              this.error.set(err.message);
              return of(null);
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((page) => {
        this.loading.set(false);
        if (!page) {
          return;
        }
        if (page.content.length === 0 && page.page > 0 && page.totalPages > 0) {
          this.navigate({ page: page.totalPages - 1 });
          return;
        }
        this.events.set(page.content);
        this.totalElements.set(page.totalElements);
      });
  }

  onPage(event: PageEvent): void {
    this.navigate({ page: event.pageIndex, size: event.pageSize });
  }

  onSort(sort: Sort): void {
    this.navigate({ page: 0, sort: sort.direction ? `${sort.active},${sort.direction}` : DEFAULT_SORT });
  }

  reload(): void {
    this.refresh$.next();
  }

  confirmDelete(event: Event): void {
    ConfirmDialogComponent.open(this.dialog, {
      title: 'Excluir evento',
      message: `Tem certeza que deseja excluir o evento "${event.title}"? Esta ação não poderá ser desfeita pela interface.`,
      confirmText: 'Excluir',
    })
      .pipe(
        filter(Boolean),
        switchMap(() => this.eventService.delete(event.id)),
      )
      .subscribe({
        next: () => {
          this.notification.success(`Evento "${event.title}" excluído com sucesso.`);
          this.reload();
        },
        error: (err: ApiError) => {
          this.notification.error(err.message);
          this.reload();
        },
      });
  }

  /** Atualiza os query params omitindo valores padrão, para manter a URL limpa. */
  private navigate(changes: Partial<PageQuery>): void {
    const next = { ...this.query(), ...changes };
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: {
        page: next.page || null,
        size: next.size === 10 ? null : next.size,
        sort: next.sort === DEFAULT_SORT ? null : next.sort,
      },
    });
  }

  /** Lê e sanitiza os query params (valores manipulados na URL voltam ao padrão). */
  private toQuery(params: ParamMap): PageQuery {
    const page = Math.max(0, Number.parseInt(params.get('page') ?? '0', 10) || 0);
    const requestedSize = Number.parseInt(params.get('size') ?? '10', 10);
    const size = PAGE_SIZE_OPTIONS.includes(requestedSize) ? requestedSize : 10;
    const [field, direction] = (params.get('sort') ?? DEFAULT_SORT).split(',');
    const sort =
      SORTABLE_FIELDS.includes(field) && ['asc', 'desc'].includes(direction)
        ? `${field},${direction}`
        : DEFAULT_SORT;
    return { page, size, sort };
  }
}
