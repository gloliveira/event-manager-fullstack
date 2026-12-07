import { Component } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterLinkActive } from '@angular/router';

@Component({
  selector: 'app-navbar',
  imports: [MatToolbarModule, MatButtonModule, MatIconModule, RouterLink, RouterLinkActive],
  template: `
    <mat-toolbar class="navbar">
      <a routerLink="/events" class="brand" aria-label="Página inicial">
        <mat-icon>event_available</mat-icon>
        <span>Event Manager</span>
      </a>
      <span class="spacer"></span>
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
      </nav>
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
      gap: 8px;
    }
    .active {
      background: var(--mat-sys-secondary-container);
    }
    @media (max-width: 600px) {
      .label {
        display: none;
      }
    }
  `,
})
export class NavbarComponent {}
