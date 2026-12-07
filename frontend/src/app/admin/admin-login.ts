import { Component, inject, output, signal } from '@angular/core';
import { form, FormField } from '@angular/forms/signals';
import { AdminAccess } from './admin-access';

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

  protected logIn(event: SubmitEvent): void {
    event.preventDefault();
    this.adminAccess.logIn(this.credentials().password).subscribe(() => {
      this.loggedIn.emit();
    });
  }
}
