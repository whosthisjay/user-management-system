import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Router, RouterLink } from '@angular/router';
import { Gender } from '../../core/models/api.models';
import { AuthService } from '../../core/services/auth.service';
import { ToastService } from '../../core/services/toast.service';
import { extractErrorMessage } from '../../core/utils/error.util';

const PASSWORD_REGEX = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9\s]).{8,100}$/;
const MOBILE_REGEX = /^[6-9]\d{9}$/;

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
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

        <h1>Create account</h1>
        <p class="subtitle">Register your profile to access the console</p>

        @if (errorMessage()) {
          <div class="error-banner">{{ errorMessage() }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" class="register-form">
          <div class="form-grid">
            <mat-form-field>
              <mat-label>Full Name</mat-label>
              <input matInput formControlName="name" placeholder="Aarav Sharma">
              @if (form.controls.name.touched && form.controls.name.invalid) {
                <mat-error>2–100 characters required</mat-error>
              }
            </mat-form-field>

            <mat-form-field>
              <mat-label>Age</mat-label>
              <input matInput type="number" formControlName="age" min="1" max="120">
              @if (form.controls.age.touched && form.controls.age.invalid) {
                <mat-error>Age must be 1–120</mat-error>
              }
            </mat-form-field>

            <mat-form-field>
              <mat-label>Mobile Number</mat-label>
              <input matInput formControlName="mobileNumber" placeholder="9876543210">
              @if (form.controls.mobileNumber.touched && form.controls.mobileNumber.invalid) {
                <mat-error>10-digit number starting with 6–9</mat-error>
              }
            </mat-form-field>

            <mat-form-field>
              <mat-label>Gender</mat-label>
              <mat-select formControlName="gender">
                <mat-option value="MALE">MALE</mat-option>
                <mat-option value="FEMALE">FEMALE</mat-option>
                <mat-option value="OTHER">OTHER</mat-option>
              </mat-select>
            </mat-form-field>

            <mat-form-field>
              <mat-label>Email</mat-label>
              <input matInput type="email" formControlName="email" placeholder="aarav@example.com">
              @if (form.controls.email.touched && form.controls.email.invalid) {
                <mat-error>Valid email required</mat-error>
              }
            </mat-form-field>

            <mat-form-field>
              <mat-label>Password</mat-label>
              <input matInput [type]="hidePassword() ? 'password' : 'text'" formControlName="password">
              <button mat-icon-button matSuffix type="button" (click)="hidePassword.set(!hidePassword())">
                <mat-icon>{{ hidePassword() ? 'visibility_off' : 'visibility' }}</mat-icon>
              </button>
              @if (form.controls.password.touched && form.controls.password.invalid) {
                <mat-error>Min 8 chars, upper, lower, digit &amp; symbol</mat-error>
              }
            </mat-form-field>
          </div>

          <mat-form-field>
            <mat-label>Address</mat-label>
            <input matInput formControlName="address" placeholder="221B Baker Street, Bengaluru">
            @if (form.controls.address.touched && form.controls.address.invalid) {
              <mat-error>Address is required</mat-error>
            }
          </mat-form-field>

          <mat-form-field>
            <mat-label>Hobbies (comma-separated)</mat-label>
            <input matInput formControlName="hobbiesText" placeholder="Reading, Cycling, Photography">
            @if (form.controls.hobbiesText.touched && parseHobbies().length === 0) {
              <mat-error>At least one hobby is required</mat-error>
            }
          </mat-form-field>

          <button mat-flat-button type="submit" class="submit-btn" [disabled]="loading()">
            {{ loading() ? 'Creating account...' : 'Create account' }}
          </button>
        </form>

        <p class="footer-text">
          Already registered? <a routerLink="/login">Sign in</a>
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
      padding: 28px 16px;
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
      max-width: 620px;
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
    .register-form {
      display: flex;
      flex-direction: column;
      gap: 14px;
    }
    .form-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
      gap: 14px;
    }
    .submit-btn {
      height: 44px;
      border-radius: 999px;
      margin-top: 6px;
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
export class RegisterComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly toastService = inject(ToastService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly hidePassword = signal(true);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
    age: [25, [Validators.required, Validators.min(1), Validators.max(120)]],
    address: ['', [Validators.required, Validators.maxLength(255)]],
    mobileNumber: ['', [Validators.required, Validators.pattern(MOBILE_REGEX)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    password: ['', [Validators.required, Validators.pattern(PASSWORD_REGEX)]],
    gender: ['MALE' as Gender, [Validators.required]],
    hobbiesText: ['', [Validators.required]]
  });

  parseHobbies(): string[] {
    return this.form.controls.hobbiesText.value
      .split(',')
      .map((item) => item.trim())
      .filter((item) => item.length > 0);
  }

  submit(): void {
    const hobbies = this.parseHobbies();
    if (this.form.invalid || hobbies.length === 0) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    const raw = this.form.getRawValue();
    this.authService
      .register({
        name: raw.name.trim(),
        age: Number(raw.age),
        address: raw.address.trim(),
        mobileNumber: raw.mobileNumber.trim(),
        email: raw.email.trim(),
        password: raw.password,
        gender: raw.gender,
        hobbies
      })
      .subscribe({
        next: () => {
          this.loading.set(false);
          this.toastService.success('Account created successfully');
          void this.router.navigate(['/users']);
        },
        error: (err) => {
          this.loading.set(false);
          this.errorMessage.set(extractErrorMessage(err, 'Registration failed'));
        }
      });
  }
}
