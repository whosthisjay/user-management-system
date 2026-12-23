import { CommonModule, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Gender, User, UserPatchRequest } from '../../core/models/api.models';
import { ToastService } from '../../core/services/toast.service';
import { UserService } from '../../core/services/user.service';
import { extractErrorMessage } from '../../core/utils/error.util';

const PASSWORD_REGEX = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9\s]).{8,100}$/;
const MOBILE_REGEX = /^[6-9]\d{9}$/;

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
  template: `
    <h2 mat-dialog-title>
      @switch (data.mode) {
        @case ('create') { Create User }
        @case ('edit') { Edit User (PUT) }
        @case ('patch') { Quick Update User (PATCH) }
        @case ('view') { User Profile }
      }
    </h2>

    <mat-dialog-content>
      @if (data.mode === 'view' && data.user; as user) {
        <div class="detail-grid">
          <div><span class="detail-label">ID</span><div>#{{ user.id }}</div></div>
          <div><span class="detail-label">Full Name</span><div>{{ user.name }}</div></div>
          <div><span class="detail-label">Email</span><div>{{ user.email }}</div></div>
          <div><span class="detail-label">Mobile</span><div>{{ user.mobileNumber }}</div></div>
          <div><span class="detail-label">Age</span><div>{{ user.age }}</div></div>
          <div><span class="detail-label">Gender</span><div>{{ user.gender }}</div></div>
          <div class="full-span"><span class="detail-label">Address</span><div>{{ user.address }}</div></div>
          <div class="full-span"><span class="detail-label">Hobbies</span><div>{{ user.hobbies.join(', ') }}</div></div>
          <div><span class="detail-label">Created</span><div>{{ user.createdAt | date:'medium' }}</div></div>
          <div><span class="detail-label">Updated</span><div>{{ user.updatedAt | date:'medium' }}</div></div>
        </div>
      } @else {
        @if (errorMessage()) {
          <div class="error-banner">{{ errorMessage() }}</div>
        }

        <form [formGroup]="form" id="userDialogForm" (ngSubmit)="save()" class="dialog-form">
          <div class="form-grid">
            <mat-form-field>
              <mat-label>Full Name</mat-label>
              <input matInput formControlName="name">
            </mat-form-field>

            <mat-form-field>
              <mat-label>Age</mat-label>
              <input matInput type="number" formControlName="age" min="1" max="120">
            </mat-form-field>

            <mat-form-field>
              <mat-label>Mobile Number</mat-label>
              <input matInput formControlName="mobileNumber">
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
              <input matInput type="email" formControlName="email">
            </mat-form-field>

            <mat-form-field>
              <mat-label>
                {{ data.mode === 'patch' ? 'Password (optional)' : 'Password' }}
              </mat-label>
              <input matInput type="password" formControlName="password">
            </mat-form-field>
          </div>

          <mat-form-field>
            <mat-label>Address</mat-label>
            <input matInput formControlName="address">
          </mat-form-field>

          <mat-form-field>
            <mat-label>Hobbies (comma-separated)</mat-label>
            <input matInput formControlName="hobbiesText">
          </mat-form-field>
        </form>
      }
    </mat-dialog-content>

    <mat-dialog-actions align="end">
      @if (data.mode === 'view') {
        <button mat-flat-button (click)="dialogRef.close(false)">Close</button>
      } @else {
        <button mat-stroked-button type="button" (click)="dialogRef.close(false)">Cancel</button>
        <button mat-flat-button type="submit" form="userDialogForm" [disabled]="saving()">
          {{ saving() ? 'Saving...' : 'Save Changes' }}
        </button>
      }
    </mat-dialog-actions>
  `,
  styles: [`
    .dialog-form {
      display: flex;
      flex-direction: column;
      gap: 14px;
      padding-top: 6px;
    }
    .form-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: 14px;
    }
    .detail-grid {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: 14px;
      padding: 6px 0;
    }
    .detail-label {
      display: block;
      font-size: 11.5px;
      color: #71717a;
      margin-bottom: 2px;
    }
    .full-span {
      grid-column: 1 / -1;
    }
    .error-banner {
      background: #fef2f2;
      color: #b91c1c;
      border: 1px solid #fee2e2;
      border-radius: 10px;
      padding: 10px 12px;
      margin: 6px 0 10px;
      font-size: 13px;
    }
  `]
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
    const hobbies = this.form.controls.hobbiesText.value
      .split(',')
      .map((item) => item.trim())
      .filter((item) => item.length > 0);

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
