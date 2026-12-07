import { Component, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';

import { environment } from '../../../../../environments/environment';
import { AuthService } from '../../../../core/auth/auth.service';
import { ApiError } from '../../../../core/models';
import { NotificationService } from '../../../../core/services/notification.service';

const DEFAULT_REDIRECT = '/events';

/**
 * Tela de login (`/login`).
 *
 * - Reactive Form com as mesmas regras do `LoginRequestDTO` do backend (obrigatório, tamanho máximo);
 * - após autenticar, redireciona para `returnUrl` (preenchido pelo `authGuard`) ou para `/events`;
 * - `returnUrl` é validado para aceitar apenas caminhos internos, evitando *open redirect*.
 */
@Component({
  selector: 'app-login',
  imports: [
    ReactiveFormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
  ],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
})
export class LoginComponent {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly notification = inject(NotificationService);

  /** Query param `?returnUrl=` vinculado automaticamente pelo router. */
  readonly returnUrl = input<string>();

  readonly demoCredentials = environment.demoCredentials;
  readonly hidePassword = signal(true);
  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.group({
    username: ['', [Validators.required, Validators.maxLength(100)]],
    password: ['', [Validators.required, Validators.maxLength(200)]],
  });

  submit(): void {
    this.errorMessage.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { username, password } = this.form.getRawValue();
    this.submitting.set(true);
    this.auth
      .login({ username: username.trim(), password })
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: (session) => {
          this.notification.success(`Bem-vindo, ${session.username}!`);
          void this.router.navigateByUrl(this.safeReturnUrl());
        },
        error: (err: ApiError) => {
          this.errorMessage.set(err.status === 401 ? 'Usuário ou senha inválidos.' : err.message);
          this.form.controls.password.reset();
        },
      });
  }

  /** Preenche o formulário com o usuário seed de demonstração. */
  useDemoCredentials(): void {
    if (this.demoCredentials) {
      this.form.setValue({ ...this.demoCredentials });
      this.errorMessage.set(null);
    }
  }

  togglePasswordVisibility(): void {
    this.hidePassword.update((hidden) => !hidden);
  }

  /** Aceita somente caminhos relativos internos (ex.: `/events/3`), bloqueando `//evil.com` e URLs absolutas. */
  private safeReturnUrl(): string {
    const url = this.returnUrl();
    const isInternalPath = !!url && url.startsWith('/') && !url.startsWith('//') && !url.startsWith('/login');
    return isInternalPath ? url : DEFAULT_REDIRECT;
  }
}
