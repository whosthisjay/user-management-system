import { HttpErrorResponse } from '@angular/common/http';
import { ErrorDetails } from '../models/api.models';

export function extractErrorMessage(error: unknown, fallback = 'An unexpected error occurred'): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }

  const payload = error.error as Partial<ErrorDetails> | null;
  if (payload?.validationErrors && Object.keys(payload.validationErrors).length > 0) {
    return Object.entries(payload.validationErrors)
      .map(([field, msg]) => `${field}: ${msg}`)
      .join(' | ');
  }

  if (payload?.message) {
    return payload.message;
  }

  if (error.status === 0) {
    return 'Cannot reach the backend server. Verify Spring Boot is running on port 8080.';
  }

  return error.message || fallback;
}
