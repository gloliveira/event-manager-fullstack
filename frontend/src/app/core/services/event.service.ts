import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { EVENTS_API_URL } from '../config/api.config';
import { Event, EventFilter, EventRequest, PageQuery, PageResponse } from '../models';

/**
 * Cliente HTTP da API de eventos (`/api/events`).
 *
 * Mantém-se propositalmente "fino": apenas monta as requisições. Token JWT, indicador de
 * carregamento e normalização de erros são responsabilidade dos interceptors
 * (`authInterceptor`, `loadingInterceptor`, `errorInterceptor`), portanto os erros emitidos
 * pelos observables já chegam como `ApiError`.
 */
@Injectable({ providedIn: 'root' })
export class EventService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = inject(EVENTS_API_URL);

  /**
   * Lista eventos ativos com paginação e filtros no servidor.
   *
   * Filtros vazios não são enviados. O total retornado (`totalElements`) considera apenas os
   * eventos que atendem aos filtros.
   *
   * @param query página (base 0), tamanho, ordenação no formato `campo,direcao` (ex.: `title,asc`)
   *              e filtros opcionais de título, local e intervalo de datas
   */
  list(query: PageQuery & EventFilter): Observable<PageResponse<Event>> {
    const { page, size, sort, title, location, dateFrom, dateTo } = query;
    let params = new HttpParams().set('page', page).set('size', size);
    if (sort) {
      params = params.set('sort', sort);
    }
    const filters: EventFilter = { title, location, dateFrom, dateTo };
    for (const [key, value] of Object.entries(filters)) {
      if (value?.trim()) {
        params = params.set(key, value.trim());
      }
    }
    return this.http.get<PageResponse<Event>>(this.baseUrl, { params });
  }

  /** Busca um evento ativo. Emite `ApiError` com status 404 se não existir ou tiver sido removido. */
  getById(id: number): Observable<Event> {
    return this.http.get<Event>(`${this.baseUrl}/${id}`);
  }

  /** Cria um evento. Em caso de 400, `ApiError.fieldErrors` indica os campos inválidos. */
  create(request: EventRequest): Observable<Event> {
    return this.http.post<Event>(this.baseUrl, request);
  }

  /** Substitui todos os campos editáveis do evento (PUT). */
  update(id: number, request: EventRequest): Observable<Event> {
    return this.http.put<Event>(`${this.baseUrl}/${id}`, request);
  }

  /** Exclusão lógica (soft delete) no backend; responde 204 sem corpo. */
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
