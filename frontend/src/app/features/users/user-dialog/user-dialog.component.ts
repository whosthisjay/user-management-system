import { CommonModule, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Gender, User, UserPatchRequest } from '../../../core/models/api.models';
import { ToastService } from '../../../core/services/toast.service';
import { UserService } from '../../../core/services/user.service';
import { extractErrorMessage } from '../../../core/utils/error.util';
import { MOBILE_REGEX, PASSWORD_REGEX, parseCommaList } from '../../../core/utils/form.util';

export interface UserDialogData {
  mode: 'create' | 'edit' | 'patch' | 'view';
  user?: User;
}

@Component({
  selector: 'app-user-dialog',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    DatePipe,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule
  ],
  templateUrl: './user-dialog.component.html',
  styleUrl: './user-dialog.component.scss'
})
export class UserDialogComponent {
  readonly dialogRef = inject(MatDialogRef<UserDialogComponent>);
  readonly data = inject<UserDialogData>(MAT_DIALOG_DATA);
  private readonly fb = inject(FormBuilder);
  private readonly userService = inject(UserService);
  private readonly toastService = inject(ToastService);

  readonly saving = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    name: [this.data.user?.name ?? '', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
    age: [this.data.user?.age ?? 25, [Validators.required, Validators.min(1), Validators.max(120)]],
    address: [this.data.user?.address ?? '', [Validators.required, Validators.maxLength(255)]],
    mobileNumber: [this.data.user?.mobileNumber ?? '', [Validators.required, Validators.pattern(MOBILE_REGEX)]],
    email: [this.data.user?.email ?? '', [Validators.required, Validators.email]],
    password: [
      '',
      this.data.mode === 'patch'
        ? [Validators.pattern(PASSWORD_REGEX)]
        : [Validators.required, Validators.pattern(PASSWORD_REGEX)]
    ],
    gender: [(this.data.user?.gender ?? 'MALE') as Gender, [Validators.required]],
    hobbiesText: [this.data.user?.hobbies.join(', ') ?? '', [Validators.required]]
  });

  save(): void {
    const hobbies = parseCommaList(this.form.controls.hobbiesText.value);
    if (this.form.invalid || hobbies.length === 0) {
      this.form.markAllAsTouched();
      this.errorMessage.set('Please fill all required fields matching validation rules.');
      return;
    }

    const raw = this.form.getRawValue();
    this.saving.set(true);
    this.errorMessage.set(null);

    if (this.data.mode === 'create') {
      this.userService
        .createUser({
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
          next: () => this.finish('User created successfully'),
          error: (err) => this.fail(err)
        });
      return;
    }

    const target = this.data.user;
    if (!target) return;

    if (this.data.mode === 'edit') {
      this.userService
        .updateUser(target.id, {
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
          next: () => this.finish('User updated successfully'),
          error: (err) => this.fail(err)
        });
      return;
    }

    const patchPayload: UserPatchRequest = {
      name: raw.name.trim(),
      age: Number(raw.age),
      address: raw.address.trim(),
      mobileNumber: raw.mobileNumber.trim(),
      email: raw.email.trim(),
      gender: raw.gender,
      hobbies
    };
    if (raw.password.trim()) {
      patchPayload.password = raw.password;
    }

    this.userService.patchUser(target.id, patchPayload).subscribe({
      next: () => this.finish('User updated (PATCH)'),
      error: (err) => this.fail(err)
    });
  }

  private finish(message: string): void {
    this.saving.set(false);
    this.toastService.success(message);
    this.dialogRef.close(true);
  }

  private fail(err: unknown): void {
    this.saving.set(false);
    this.errorMessage.set(extractErrorMessage(err, 'Operation failed'));
  }
}
