import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { extractErrorMessage } from '../../core/utils/error.util';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule
  ],
  template: `
    <div class="auth-page page-shell">
      <mat-card class="auth-card" appearance="outlined">
        <div class="brand-row">
          <span class="brand-dot"></span>
          <span>UserHub</span>
        </div>

        <h1>Sign in</h1>
        <p class="subtitle">Continue to your User &amp; Master Data workspace</p>

        @if (errorMessage()) {
          <div class="error-banner">{{ errorMessage() }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" class="auth-form">
          <mat-form-field>
            <mat-label>Email</mat-label>
            <input matInput type="email" formControlName="email" placeholder="aarav.sharma@example.com">
            @if (form.controls.email.touched && form.controls.email.invalid) {
              <mat-error>Enter a valid email address</mat-error>
            }
          </mat-form-field>

          <mat-form-field>
            <mat-label>Password</mat-label>
            <input matInput [type]="hidePassword() ? 'password' : 'text'" formControlName="password">
            <button
              mat-icon-button
              matSuffix
              type="button"
              (click)="hidePassword.set(!hidePassword())"
              [attr.aria-label]="'Toggle password visibility'"
            >
              <mat-icon>{{ hidePassword() ? 'visibility_off' : 'visibility' }}</mat-icon>
            </button>
            @if (form.controls.password.touched && form.controls.password.invalid) {
              <mat-error>Password is required</mat-error>
            }
          </mat-form-field>

          <button mat-flat-button type="submit" class="submit-btn" [disabled]="loading()">
            {{ loading() ? 'Signing in...' : 'Sign in' }}
          </button>
        </form>

        <p class="footer-text">
          New to UserHub? <a routerLink="/register">Create an account</a>
        </p>
      </mat-card>
    </div>
  `,
  styles: [`
    .auth-page {
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px 16px;
      background-color: #f6f8f6;
      background-image:
        linear-gradient(to right, rgba(78, 141, 111, 0.09) 1px, transparent 1px),
        linear-gradient(to bottom, rgba(78, 141, 111, 0.09) 1px, transparent 1px),
        linear-gradient(to right, rgba(107, 117, 112, 0.05) 1px, transparent 1px),
        linear-gradient(to bottom, rgba(107, 117, 112, 0.05) 1px, transparent 1px);
      background-size: 120px 120px, 120px 120px, 24px 24px, 24px 24px;
    }
    .auth-card {
      width: 100%;
      max-width: 400px;
      padding: 32px;
      border-radius: 18px;
      border-color: #e1e6e2;
      background: #ffffff;
    }
    .brand-row {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      font-weight: 600;
      font-size: 14px;
      margin-bottom: 18px;
      color: #1f2723;
    }
    .brand-dot {
      width: 16px;
      height: 16px;
      border-radius: 50%;
      background: #4e8d6f;
    }
    h1 {
      margin: 0;
      font-size: 22px;
      font-weight: 600;
      letter-spacing: -0.02em;
      color: #1f2723;
    }
    .subtitle {
      margin: 4px 0 22px;
      color: #6b7570;
      font-size: 13.5px;
    }
    .auth-form {
      display: flex;
      flex-direction: column;
      gap: 14px;
    }
    .submit-btn {
      height: 44px;
      border-radius: 999px;
      margin-top: 4px;
    }
    .error-banner {
      background: #fdf0f1;
      color: #8f242d;
      border: 1px solid #f9d6da;
      border-radius: 10px;
      padding: 10px 12px;
      margin-bottom: 16px;
      font-size: 13px;
    }
    .footer-text {
      margin: 20px 0 0;
      text-align: center;
      color: #6b7570;
      font-size: 13px;
    }
    .footer-text a {
      color: #3d755a;
      font-weight: 600;
      text-decoration: underline;
    }
  `]
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly toastService = inject(ToastService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly hidePassword = signal(true);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]]
  });

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    this.authService.login(this.form.getRawValue()).subscribe({
      next: () => {
        this.loading.set(false);
        this.toastService.success('Signed in successfully');
        void this.router.navigate(['/users']);
      },
      error: (err) => {
        this.loading.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'Invalid email or password'));
      }
    });
  }
}
