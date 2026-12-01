import { HttpErrorResponse } from '@angular/common/http';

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
