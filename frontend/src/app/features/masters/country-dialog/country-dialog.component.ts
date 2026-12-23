import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { Country } from '../../../core/models/api.models';
import { CountryService } from '../../../core/services/country.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/utils/error.util';

export interface CountryDialogData {
  country?: Country;
}

@Component({
  selector: 'app-country-dialog',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSlideToggleModule,
    MatButtonModule
  ],
  templateUrl: './country-dialog.component.html',
  styleUrl: './country-dialog.component.scss'
})
export class CountryDialogComponent {
  readonly dialogRef = inject(MatDialogRef<CountryDialogComponent>);
  readonly data = inject<CountryDialogData>(MAT_DIALOG_DATA);
  private readonly fb = inject(FormBuilder);
  private readonly countryService = inject(CountryService);
  private readonly toastService = inject(ToastService);

  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    name: [this.data.country?.name ?? '', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
    code: [this.data.country?.code ?? '', [Validators.required, Validators.pattern(/^[A-Za-z]{2,3}$/)]],
    phoneCode: [this.data.country?.phoneCode ?? '+', [Validators.required, Validators.pattern(/^\+[1-9]\d{0,4}$/)]],
    active: [this.data.country?.active ?? true]
  });

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorMessage.set('Enter valid country name, 2–3 letter ISO code, and phone code (e.g. +91).');
      return;
    }

    const raw = this.form.getRawValue();
    const payload = {
      name: raw.name.trim(),
      code: raw.code.trim().toUpperCase(),
      phoneCode: raw.phoneCode.trim(),
      active: raw.active
    };

    this.saving.set(true);
    this.errorMessage.set(null);

    const request$ = this.data.country
      ? this.countryService.updateCountry(this.data.country.id, payload)
      : this.countryService.createCountry(payload);

    request$.subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.toastService.success(this.data.country ? `Updated "${saved.name}"` : `Created "${saved.name}"`);
        this.dialogRef.close(true);
      },
      error: (err) => {
        this.saving.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'Failed to save country'));
      }
    });
  }
}
