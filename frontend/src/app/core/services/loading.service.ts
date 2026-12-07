import { Injectable, computed, signal } from '@angular/core';

/**
 * Estado global de carregamento, alimentado pelo `loadingInterceptor`.
 *
 * Usa um **contador** em vez de um booleano: com requisições paralelas, o indicador só some
 * quando a última delas termina.
 */
@Injectable({ providedIn: 'root' })
export class LoadingService {
  private readonly pendingRequests = signal(0);

  readonly isLoading = computed(() => this.pendingRequests() > 0);

  show(): void {
    this.pendingRequests.update((count) => count + 1);
  }

  hide(): void {
    this.pendingRequests.update((count) => Math.max(0, count - 1));
  }
}
