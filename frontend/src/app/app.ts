import { Component, inject } from '@angular/core';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterOutlet } from '@angular/router';

import { LoadingService } from './core/services/loading.service';
import { NavbarComponent } from './shared/components/navbar/navbar.component';

/**
 * Shell da aplicação: navbar, barra de progresso global (ligada ao `LoadingService`)
 * e o `router-outlet` onde as features são renderizadas.
 */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, NavbarComponent, MatProgressBarModule],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly loading = inject(LoadingService);
}
