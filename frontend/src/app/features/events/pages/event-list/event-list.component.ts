import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AbstractControl, NonNullableFormBuilder, ReactiveFormsModule, ValidationErrors } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSortModule, Sort, SortDirection } from '@angular/material/sort';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { ActivatedRoute, ParamMap, Router, RouterLink } from '@angular/router';
import {
  BehaviorSubject,
  catchError,
  combineLatest,
  debounceTime,
  filter,
  map,
  of,
  switchMap,
  tap,
} from 'rxjs';

import { ApiError, Event, EventFilter, PageQuery } from '../../../../core/models';
import { EventService } from '../../../../core/services/event.service';
import { NotificationService } from '../../../../core/services/notification.service';
import { ConfirmDialogComponent } from '../../../../shared/components/confirm-dialog/confirm-dialog.component';
import { EmptyStateComponent } from '../../../../shared/components/empty-state/empty-state.component';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { isPast, isValidIsoDate } from '../../utils/date-time.utils';

const DEFAULT_SORT = 'eventDateTime,asc';
const SORTABLE_FIELDS = ['title', 'eventDateTime', 'location', 'createdAt'];
const PAGE_SIZE_OPTIONS = [5, 10, 20, 50];

/** Tempo de espera após a última tecla antes de consultar o servidor. */
const FILTER_DEBOUNCE_MS = 400;
/** Limites iguais aos validados pelo backend (`EventFilterDTO`) e às colunas do banco. */
const FILTER_LIMITS = { title: 100, location: 200 } as const;

/** Parâmetros da listagem: paginação/ordenação mais os filtros opcionais. */
type ListQuery = PageQuery & EventFilter;

const FILTER_KEYS = ['title', 'location', 'dateFrom', 'dateTo'] as const;

/** Valida o intervalo no formulário (`yyyy-MM-dd` ordena corretamente como texto). */
function dateRangeValidator(group: AbstractControl): ValidationErrors | null {
  const from = group.get('dateFrom')?.value as string;
  const to = group.get('dateTo')?.value as string;
  return from && to && from > to ? { dateRange: true } : null;
}

/** Compara apenas os filtros, tratando ausente e vazio como equivalentes. */
function sameFilter(a: EventFilter, b: EventFilter): boolean {
  return FILTER_KEYS.every((key) => (a[key] ?? '') === (b[key] ?? ''));
}

/**
 * Listagem paginada de eventos (`/events`) com filtros por título, local e intervalo de datas.
 *
 * **Fonte da verdade na URL:** página, tamanho, ordenação e filtros ficam nos query params
 * (`?page=1&size=20&sort=title,asc&title=angular&dateFrom=2027-03-01`). Mudanças no paginador,
 * na ordenação ou nos filtros apenas navegam; a subscription em `queryParamMap` dispara a busca.
 * Assim, F5, voltar do detalhe e compartilhar o link preservam o estado.
 *
 * **Filtros:** os campos de texto aguardam {@link FILTER_DEBOUNCE_MS} ms sem digitação antes de
 * consultar (evita uma requisição por tecla); qualquer mudança volta para a primeira página. Se a
 * data inicial for posterior à final, o formulário mostra o erro e a consulta não é feita. A tela
 * também sanitiza os query params (valores manipulados na URL são descartados).
 *
 * O `switchMap` cancela requisições anteriores se o usuário trocar de página ou digitar
 * rapidamente, evitando respostas fora de ordem.
 */
@Component({
  selector: 'app-event-list',
  imports: [
    DatePipe,
    RouterLink,
    ReactiveFormsModule,
    MatTableModule,
    MatPaginatorModule,
    MatSortModule,
    MatButtonModule,
    MatIconModule,
    MatTooltipModule,
    MatCardModule,
    MatChipsModule,
    MatFormFieldModule,
    MatInputModule,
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
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly refresh$ = new BehaviorSubject<void>(undefined);

  readonly displayedColumns = ['title', 'eventDateTime', 'location', 'actions'];
  readonly pageSizeOptions = PAGE_SIZE_OPTIONS;
  readonly filterLimits = FILTER_LIMITS;

  readonly filterForm = this.fb.group(
    { title: '', location: '', dateFrom: '', dateTo: '' },
    { validators: dateRangeValidator },
  );

  readonly events = signal<Event[]>([]);
  readonly totalElements = signal(0);
  readonly query = signal<ListQuery>({ page: 0, size: 10, sort: DEFAULT_SORT });
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  readonly sortActive = computed(() => (this.query().sort ?? DEFAULT_SORT).split(',')[0]);
  readonly sortDirection = computed(
    () => ((this.query().sort ?? DEFAULT_SORT).split(',')[1] ?? 'asc') as SortDirection,
  );
  /** `true` quando a listagem atual (a que veio da URL) tem algum filtro aplicado. */
  readonly hasFilters = computed(() => FILTER_KEYS.some((key) => !!this.query()[key]));

  readonly isPast = isPast;

  constructor() {
    combineLatest([this.route.queryParamMap, this.refresh$])
      .pipe(
        map(([params]) => this.toQuery(params)),
        tap((query) => {
          this.query.set(query);
          this.syncFormWith(query);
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

    // Formulário -> URL. Só navega com o formulário válido e quando algo realmente mudou.
    this.filterForm.valueChanges
      .pipe(
        debounceTime(FILTER_DEBOUNCE_MS),
        filter(() => this.filterForm.valid),
        map(() => this.formFilter()),
        filter((formFilter) => !sameFilter(formFilter, this.query())),
        takeUntilDestroyed(),
      )
      .subscribe((formFilter) => this.navigate({ page: 0, ...formFilter }));
  }

  onPage(event: PageEvent): void {
    this.navigate({ page: event.pageIndex, size: event.pageSize });
  }

  onSort(sort: Sort): void {
    this.navigate({ page: 0, sort: sort.direction ? `${sort.active},${sort.direction}` : DEFAULT_SORT });
  }

  /** Remove todos os filtros (mantém ordenação e tamanho de página) e volta à primeira página. */
  clearFilters(): void {
    this.filterForm.reset();
    this.navigate({ page: 0, title: undefined, location: undefined, dateFrom: undefined, dateTo: undefined });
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

  /** Valores do formulário já normalizados (sem espaços nas bordas; vazio vira `undefined`). */
  private formFilter(): EventFilter {
    const raw = this.filterForm.getRawValue();
    return {
      title: raw.title.trim() || undefined,
      location: raw.location.trim() || undefined,
      dateFrom: raw.dateFrom || undefined,
      dateTo: raw.dateTo || undefined,
    };
  }

  /**
   * URL -> formulário (carga inicial, botão voltar, link compartilhado). Só altera os campos quando o
   * conteúdo difere: reescrever o que o usuário está digitando removeria, por exemplo, o espaço
   * final de "Workshop " no meio da digitação.
   */
  private syncFormWith(query: EventFilter): void {
    if (sameFilter(this.formFilter(), query)) {
      return;
    }
    this.filterForm.patchValue(
      {
        title: query.title ?? '',
        location: query.location ?? '',
        dateFrom: query.dateFrom ?? '',
        dateTo: query.dateTo ?? '',
      },
      { emitEvent: false },
    );
  }

  /** Atualiza os query params omitindo valores padrão, para manter a URL limpa. */
  private navigate(changes: Partial<ListQuery>): void {
    const next = { ...this.query(), ...changes };
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: {
        page: next.page || null,
        size: next.size === 10 ? null : next.size,
        sort: next.sort === DEFAULT_SORT ? null : next.sort,
        title: next.title || null,
        location: next.location || null,
        dateFrom: next.dateFrom || null,
        dateTo: next.dateTo || null,
      },
    });
  }

  /** Lê e sanitiza os query params (valores manipulados na URL voltam ao padrão ou são descartados). */
  private toQuery(params: ParamMap): ListQuery {
    const page = Math.max(0, Number.parseInt(params.get('page') ?? '0', 10) || 0);
    const requestedSize = Number.parseInt(params.get('size') ?? '10', 10);
    const size = PAGE_SIZE_OPTIONS.includes(requestedSize) ? requestedSize : 10;
    const [field, direction] = (params.get('sort') ?? DEFAULT_SORT).split(',');
    const sort =
      SORTABLE_FIELDS.includes(field) && ['asc', 'desc'].includes(direction)
        ? `${field},${direction}`
        : DEFAULT_SORT;

    const title = params.get('title')?.trim().slice(0, FILTER_LIMITS.title) || undefined;
    const location = params.get('location')?.trim().slice(0, FILTER_LIMITS.location) || undefined;
    const dateFrom = isValidIsoDate(params.get('dateFrom')) ? params.get('dateFrom')! : undefined;
    let dateTo = isValidIsoDate(params.get('dateTo')) ? params.get('dateTo')! : undefined;
    if (dateFrom && dateTo && dateFrom > dateTo) {
      dateTo = undefined; // intervalo invertido na URL: evita um 400 desnecessário
    }
    return { page, size, sort, title, location, dateFrom, dateTo };
  }
}
