import { HttpErrorResponse } from '@angular/common/http';
import { AbstractControl } from '@angular/forms';

/** The JSON error body returned by the backend for every failed request. */
export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors: { field: string; message: string }[];
}

/** Extracts the backend's ApiError from an HTTP failure, or null when the server was unreachable. */
export function toApiError(err: unknown): ApiError | null {
  if (
    err instanceof HttpErrorResponse &&
    err.error &&
    typeof err.error === 'object' &&
    'status' in err.error
  ) {
    return err.error as ApiError;
  }
  return null;
}

/** A human-readable message for any HTTP failure. */
export function errorMessage(err: unknown): string {
  const api = toApiError(err);
  if (api) {
    return api.message;
  }
  if (err instanceof HttpErrorResponse && err.status === 0) {
    return 'Cannot reach the server. Check that the backend is running.';
  }
  return 'Something went wrong. Please try again.';
}

/** Attaches backend field validation/conflict errors to matching form controls. */
export function applyFieldErrors(form: AbstractControl, err: unknown): void {
  const api = toApiError(err);
  if (!api) {
    return;
  }
  for (const fieldError of api.fieldErrors) {
    const control = form.get(fieldError.field);
    if (control) {
      control.setErrors({ ...(control.errors ?? {}), server: fieldError.message });
      control.markAsTouched();
    }
  }
}
