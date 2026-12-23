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
import { Gender } from '../../../core/models/api.models';
import { AuthService } from '../../../core/services/auth.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/utils/error.util';
import { MOBILE_REGEX, PASSWORD_REGEX, parseCommaList } from '../../../core/utils/form.util';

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
  templateUrl: './register.component.html',
  styleUrl: './register.component.scss'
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
    return parseCommaList(this.form.controls.hobbiesText.value);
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
