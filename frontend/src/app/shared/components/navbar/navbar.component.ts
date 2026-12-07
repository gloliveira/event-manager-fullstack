import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDividerModule } from '@angular/material/divider';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterLinkActive } from '@angular/router';

import { AuthService } from '../../../core/auth/auth.service';

/**
 * Barra de navegação global. Os links e o menu do usuário só aparecem com sessão ativa;
 * na tela de login é exibida apenas a marca.
 */
@Component({
  selector: 'app-navbar',
  imports: [
    MatToolbarModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatDividerModule,
    RouterLink,
    RouterLinkActive,
  ],
  template: `
    <mat-toolbar class="navbar">
      <a routerLink="/events" class="brand" aria-label="Página inicial">
        <mat-icon>event_available</mat-icon>
        <span>Event Manager</span>
      </a>
      <span class="spacer"></span>
      @if (auth.isAuthenticated()) {
        <nav class="links">
          <a
            mat-button
            routerLink="/events"
            routerLinkActive="active"
            [routerLinkActiveOptions]="{ exact: true }"
          >
            <mat-icon>list</mat-icon>
            <span class="label">Eventos</span>
          </a>
          <a mat-flat-button routerLink="/events/new">
            <mat-icon>add</mat-icon>
            <span class="label">Novo evento</span>
          </a>
          <button mat-icon-button [matMenuTriggerFor]="userMenu" aria-label="Menu do usuário">
            <mat-icon>account_circle</mat-icon>
          </button>
        </nav>

        <mat-menu #userMenu="matMenu" xPosition="before">
          <div class="user-info">
            <strong>{{ auth.username() }}</strong>
            <small>{{ auth.roles().join(', ') }}</small>
          </div>
          <mat-divider />
          <button mat-menu-item (click)="auth.logout()">
            <mat-icon>logout</mat-icon>
            <span>Sair</span>
          </button>
        </mat-menu>
      }
    </mat-toolbar>
  `,
  styles: `
    .navbar {
      position: sticky;
      top: 0;
      z-index: 10;
      background: var(--mat-sys-surface-container);
      border-bottom: 1px solid var(--mat-sys-outline-variant);
    }
    .brand {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      color: var(--mat-sys-primary);
      font-weight: 600;
      text-decoration: none;
    }
    .spacer {
      flex: 1;
    }
    .links {
      display: flex;
      align-items: center;
      gap: 8px;
    }
    .active {
      background: var(--mat-sys-secondary-container);
    }
    .user-info {
      display: flex;
      flex-direction: column;
      padding: 8px 16px 12px;
    }
    .user-info small {
      color: var(--mat-sys-on-surface-variant);
    }
    @media (max-width: 600px) {
      .label {
        display: none;
      }
    }
  `,
})
export class NavbarComponent {
  protected readonly auth = inject(AuthService);
}
