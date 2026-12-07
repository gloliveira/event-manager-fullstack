import { Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

/**
 * Estado vazio/erro reutilizável: ícone, título, mensagem e ações projetadas via `<ng-content>`.
 *
 * @example
 * <app-empty-state icon="event_busy" title="Nenhum evento">
 *   <a mat-flat-button routerLink="/events/new">Cadastrar</a>
 * </app-empty-state>
 */
@Component({
  selector: 'app-empty-state',
  imports: [MatIconModule],
  template: `
    <div class="state" [class.error]="variant() === 'error'">
      <mat-icon class="state-icon">{{ icon() }}</mat-icon>
      <h2>{{ title() }}</h2>
      @if (message()) {
        <p>{{ message() }}</p>
      }
      <div class="actions">
        <ng-content />
      </div>
    </div>
  `,
  styles: `
    .state {
      display: flex;
      flex-direction: column;
      align-items: center;
      text-align: center;
      gap: 8px;
      padding: 56px 16px;
    }
    h2 {
      margin: 8px 0 0;
      font: var(--mat-sys-title-large);
    }
    p {
      margin: 0;
      max-width: 480px;
      color: var(--mat-sys-on-surface-variant);
    }
    .actions {
      display: flex;
      gap: 8px;
      margin-top: 12px;
    }
    .state-icon {
      width: 56px;
      height: 56px;
      font-size: 56px;
      color: var(--mat-sys-outline);
    }
    .error .state-icon {
      color: var(--mat-sys-error);
    }
  `,
})
export class EmptyStateComponent {
  readonly icon = input('inbox');
  readonly title = input.required<string>();
  readonly message = input<string | null>(null);
  readonly variant = input<'default' | 'error'>('default');
}
