import { InjectionToken } from '@angular/core';

import { environment } from '../../../environments/environment';

export const EVENTS_API_URL = new InjectionToken<string>('EVENTS_API_URL', {
  providedIn: 'root',
  factory: () => environment.apiUrl,
});
