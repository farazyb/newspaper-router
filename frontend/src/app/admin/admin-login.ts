import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, output, signal } from '@angular/core';
import { form, FormField } from '@angular/forms/signals';
import { AdminAccess } from './admin-access';

const LOGIN_ERRORS: Partial<Record<number, string>> = {
  401: 'Wrong password. Try again.',
  409: 'No admin password is set. Run admin-password in the pod terminal.',
};

@Component({
  selector: 'app-admin-login',
  imports: [FormField],
  templateUrl: './admin-login.html',
  styleUrl: './admin-login.css',
})
export class AdminLogin {
  private readonly adminAccess = inject(AdminAccess);

  readonly loggedIn = output();

  private readonly credentials = signal({ password: '' });
  protected readonly loginForm = form(this.credentials);
  protected readonly errorMessage = signal('');

  protected logIn(event: SubmitEvent): void {
    event.preventDefault();
    this.adminAccess.logIn(this.credentials().password).subscribe({
      next: () => {
        this.loggedIn.emit();
      },
      error: (error: HttpErrorResponse) => {
        this.errorMessage.set(LOGIN_ERRORS[error.status] ?? '');
      },
    });
  }
}
