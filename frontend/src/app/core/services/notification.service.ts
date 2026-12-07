import { Injectable, inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

type NotificationType = 'success' | 'error' | 'info';

/**
 * Notificações de feedback (toasts) sobre o `MatSnackBar`.
 *
 * Centraliza duração, posição e estilo por tipo (classes `snackbar-*` em `styles.scss`);
 * erros usam `politeness: 'assertive'` para serem anunciados imediatamente por leitores de tela.
 */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly snackBar = inject(MatSnackBar);

  success(message: string): void {
    this.open(message, 'success', 3500);
  }

  error(message: string): void {
    this.open(message, 'error', 6000);
  }

  info(message: string): void {
    this.open(message, 'info', 3500);
  }

  private open(message: string, type: NotificationType, duration: number): void {
    this.snackBar.open(message, 'Fechar', {
      duration,
      horizontalPosition: 'end',
      verticalPosition: 'bottom',
      panelClass: [`snackbar-${type}`],
      politeness: type === 'error' ? 'assertive' : 'polite',
    });
  }
}
