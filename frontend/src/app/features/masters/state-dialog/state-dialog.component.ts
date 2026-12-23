import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { Country, StateItem } from '../../../core/models/api.models';
import { StateService } from '../../../core/services/state.service';
import { ToastService } from '../../../core/services/toast.service';
import { extractErrorMessage } from '../../../core/utils/error.util';

export interface StateDialogData {
  countries: Country[];
  defaultCountryId?: number | null;
  state?: StateItem;
}

@Component({
  selector: 'app-state-dialog',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatSlideToggleModule,
    MatButtonModule
  ],
  templateUrl: './state-dialog.component.html',
  styleUrl: './state-dialog.component.scss'
})
export class StateDialogComponent {
  readonly dialogRef = inject(MatDialogRef<StateDialogComponent>);
  readonly data = inject<StateDialogData>(MAT_DIALOG_DATA);
  private readonly fb = inject(FormBuilder);
  private readonly stateService = inject(StateService);
  private readonly toastService = inject(ToastService);

  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    countryId: [
      this.data.state?.countryId ?? this.data.defaultCountryId ?? this.data.countries[0]?.id ?? 0,
      [Validators.required, Validators.min(1)]
    ],
    name: [this.data.state?.name ?? '', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
    code: [this.data.state?.code ?? '', [Validators.required, Validators.pattern(/^[A-Za-z0-9-]{2,10}$/)]],
    active: [this.data.state?.active ?? true]
  });

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.errorMessage.set('Select a country and enter valid state name and code (2–10 chars).');
      return;
    }

    const raw = this.form.getRawValue();
    const payload = {
      countryId: Number(raw.countryId),
      name: raw.name.trim(),
      code: raw.code.trim().toUpperCase(),
      active: raw.active
    };

    this.saving.set(true);
    this.errorMessage.set(null);

    const request$ = this.data.state
      ? this.stateService.updateState(this.data.state.id, payload)
      : this.stateService.createState(payload);

    request$.subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.toastService.success(this.data.state ? `Updated "${saved.name}"` : `Created "${saved.name}"`);
        this.dialogRef.close(true);
      },
      error: (err) => {
        this.saving.set(false);
        this.errorMessage.set(extractErrorMessage(err, 'Failed to save state'));
      }
    });
  }
}
