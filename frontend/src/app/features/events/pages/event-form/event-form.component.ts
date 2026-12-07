import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { Router, RouterLink } from '@angular/router';
import { Observable, finalize } from 'rxjs';

import { ApiError, Event, EventRequest } from '../../../../core/models';
import { EventService } from '../../../../core/services/event.service';
import { NotificationService } from '../../../../core/services/notification.service';
import { EmptyStateComponent } from '../../../../shared/components/empty-state/empty-state.component';
import { LoadingSpinnerComponent } from '../../../../shared/components/loading-spinner/loading-spinner.component';
import { toApiDateTime, toDateTimeLocal } from '../../utils/date-time.utils';
import { EVENT_FIELD_LIMITS, futureOrPresentValidator, notBlankValidator } from '../../utils/event-validators';

type EventField = 'title' | 'description' | 'eventDateTime' | 'location';

const REQUIRED_MESSAGES: Record<EventField, string> = {
  title: 'O título é obrigatório',
  description: '',
  eventDateTime: 'A data e hora do evento são obrigatórias',
  location: 'O local é obrigatório',
};

/**
 * Formulário reativo de criação (`/events/new`) e edição (`/events/:id/edit`).
 *
 * - Validações espelham o `EventRequestDTO` do backend (obrigatórios, 100/1000/200 caracteres,
 *   data no presente ou futuro), com contador de caracteres e mensagem por campo;
 * - se o backend ainda assim rejeitar (400), os `fieldErrors` são aplicados nos controles
 *   correspondentes como erro `server`;
 * - o modo (criação/edição) é derivado da presença do parâmetro de rota `id`.
 */
@Component({
  selector: 'app-event-form',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    LoadingSpinnerComponent,
    EmptyStateComponent,
  ],
  templateUrl: './event-form.component.html',
  styleUrl: './event-form.component.scss',
})
export class EventFormComponent implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly eventService = inject(EventService);
  private readonly router = inject(Router);
  private readonly notification = inject(NotificationService);

  /** Preenchido automaticamente pelo router (withComponentInputBinding) na rota /events/:id/edit. */
  readonly id = input<string>();

  readonly limits = EVENT_FIELD_LIMITS;
  readonly minDateTime = toDateTimeLocal(new Date());

  readonly isEdit = computed(() => this.id() !== undefined);
  readonly eventId = computed(() => {
    const value = Number(this.id());
    return Number.isInteger(value) && value > 0 ? value : null;
  });

  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly loadError = signal<string | null>(null);
  readonly submitError = signal<string | null>(null);

  readonly form = this.fb.group({
    title: ['', [Validators.required, notBlankValidator, Validators.maxLength(EVENT_FIELD_LIMITS.title)]],
    description: ['', [Validators.maxLength(EVENT_FIELD_LIMITS.description)]],
    eventDateTime: ['', [Validators.required, futureOrPresentValidator]],
    location: ['', [Validators.required, notBlankValidator, Validators.maxLength(EVENT_FIELD_LIMITS.location)]],
  });

  ngOnInit(): void {
    if (!this.isEdit()) {
      return;
    }
    const id = this.eventId();
    if (id === null) {
      this.loadError.set('Identificador de evento inválido.');
      return;
    }
    this.loading.set(true);
    this.eventService
      .getById(id)
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (event) => this.patchForm(event),
        error: (err: ApiError) => this.loadError.set(err.message),
      });
  }

  /** Mensagem de erro do campo, priorizando obrigatoriedade > tamanho > data > erro do servidor. */
  errorMessage(field: EventField): string | null {
    const control = this.form.controls[field];
    const errors = control.errors;
    if (!errors) {
      return null;
    }
    if (errors['required'] || errors['blank']) {
      return REQUIRED_MESSAGES[field];
    }
    if (errors['maxlength']) {
      return `Máximo de ${errors['maxlength'].requiredLength} caracteres (atual: ${errors['maxlength'].actualLength})`;
    }
    if (errors['pastDate']) {
      return 'A data e hora devem estar no presente ou no futuro';
    }
    if (errors['invalidDate']) {
      return 'Data e hora inválidas';
    }
    if (errors['server']) {
      return errors['server'];
    }
    return 'Valor inválido';
  }

  length(field: EventField): number {
    return this.form.controls[field].value.length;
  }

  /** Valida, normaliza os textos (trim, descrição vazia vira `null`) e envia POST ou PUT. */
  submit(): void {
    this.submitError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const request: EventRequest = {
      title: raw.title.trim(),
      description: raw.description.trim() || null,
      eventDateTime: toApiDateTime(raw.eventDateTime),
      location: raw.location.trim(),
    };

    const id = this.eventId();
    const editing = this.isEdit() && id !== null;
    const operation$: Observable<Event> = editing
      ? this.eventService.update(id, request)
      : this.eventService.create(request);

    this.saving.set(true);
    operation$.pipe(finalize(() => this.saving.set(false))).subscribe({
      next: (event) => {
        this.notification.success(
          editing ? 'Evento atualizado com sucesso.' : 'Evento cadastrado com sucesso.',
        );
        this.router.navigate(['/events', event.id]);
      },
      error: (err: ApiError) => this.handleSubmitError(err),
    });
  }

  private patchForm(event: Event): void {
    this.form.setValue({
      title: event.title,
      description: event.description ?? '',
      eventDateTime: toDateTimeLocal(event.eventDateTime),
      location: event.location,
    });
  }

  /** Exibe a mensagem geral e associa cada `fieldError` do backend ao controle correspondente. */
  private handleSubmitError(err: ApiError): void {
    this.submitError.set(err.message);
    if (err.status === 400 || err.status === 404) {
      this.notification.error(err.message);
    }
    for (const fieldError of err.fieldErrors ?? []) {
      const control = this.form.get(fieldError.field);
      if (control) {
        control.setErrors({ ...control.errors, server: fieldError.message });
        control.markAsTouched();
      }
    }
  }
}
