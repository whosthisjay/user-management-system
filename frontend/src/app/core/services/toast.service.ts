import { Injectable, inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

@Injectable({ providedIn: 'root' })
export class ToastService {
  private readonly snackBar = inject(MatSnackBar);

  show(text: string, type: 'success' | 'error' | 'info' = 'info', durationMs = 3500): void {
    this.snackBar.open(text, 'Dismiss', {
      duration: durationMs,
      panelClass: type === 'error' ? ['snackbar-error'] : ['snackbar-success']
    });
  }

  success(text: string): void {
    this.show(text, 'success');
  }

  error(text: string): void {
    this.show(text, 'error', 5500);
  }
}
