import { HttpErrorResponse, httpResource } from '@angular/common/http';

export type CurrentUser =
  | { role: 'admin' }
  | { role: 'driver'; driver_code: string };

/** Loads who is calling the API; an error with status 401 means no session. */
export function currentUserResource() {
  return httpResource<CurrentUser>(() => '/api/me');
}

/** Whether the error says nothing about the session: the server could not answer. */
export function isServerFailure(error: Error | undefined): boolean {
  return (
    error !== undefined &&
    !(error instanceof HttpErrorResponse && error.status === 401)
  );
}
