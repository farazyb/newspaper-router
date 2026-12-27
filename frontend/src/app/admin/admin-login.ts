import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, output, signal } from '@angular/core';
import { form, FormField } from '@angular/forms/signals';
import { finalize } from 'rxjs';
import { ErrorMessage } from '../messages/error-message';
import { Spinner } from '../messages/spinner';
import { AdminAccess } from './admin-access';

const LOGIN_ERRORS: Partial<Record<number, string>> = {
  401: 'Wrong password. Try again.',
  409: 'No admin password is set. Run admin-password in the pod terminal.',
  429: 'Too many wrong passwords. Wait up to 15 minutes and try again.',
};
const OTHER_LOGIN_ERROR = 'Could not log in. Try again.';

@Component({
  selector: 'app-admin-login',
  imports: [ErrorMessage, FormField, Spinner],
  templateUrl: './admin-login.html',
  host: { class: 'block max-w-md' },
})
export class AdminLogin {
  private readonly adminAccess = inject(AdminAccess);

  readonly loggedIn = output();

  private readonly credentials = signal({ password: '' });
  protected readonly loginForm = form(this.credentials);
  protected readonly errorMessage = signal('');
  protected readonly isLoggingIn = signal(false);

  protected logIn(event: SubmitEvent): void {
    event.preventDefault();
    this.isLoggingIn.set(true);
    this.adminAccess
      .logIn(this.credentials().password)
      .pipe(
        finalize(() => {
          this.isLoggingIn.set(false);
        }),
      )
      .subscribe({
        next: () => {
          this.loggedIn.emit();
        },
        error: (error: HttpErrorResponse) => {
          this.errorMessage.set(
            LOGIN_ERRORS[error.status] ?? OTHER_LOGIN_ERROR,
          );
        },
      });
  }
}
