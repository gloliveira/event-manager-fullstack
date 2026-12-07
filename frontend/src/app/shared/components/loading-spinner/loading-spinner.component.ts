import { Component, input } from '@angular/core';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

/**
 * Indicador de carregamento local (dentro de um card/página), usado na primeira carga dos dados.
 * Para requisições em geral existe a barra de progresso global no `App`.
 *
 * @example <app-loading-spinner message="Carregando eventos..." />
 */
@Component({
  selector: 'app-loading-spinner',
  imports: [MatProgressSpinnerModule],
  template: `
    <div class="spinner" role="status" aria-live="polite">
      <mat-spinner [diameter]="diameter()" />
      @if (message()) {
        <p>{{ message() }}</p>
      }
    </div>
  `,
  styles: `
    .spinner {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 16px;
      padding: 48px 16px;
      color: var(--mat-sys-on-surface-variant);
    }
  `,
})
export class LoadingSpinnerComponent {
  readonly message = input('Carregando...');
  readonly diameter = input(48);
}
