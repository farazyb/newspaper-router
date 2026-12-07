import { Component, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { AdminAccess } from './admin-access';
import { AdminLogin } from './admin-login';

@Component({
  selector: 'app-admin-page',
  imports: [AdminLogin],
  templateUrl: './admin-page.html',
  styleUrl: './admin-page.css',
})
export class AdminPage {
  private readonly adminAccess = inject(AdminAccess);

  protected readonly currentUser = rxResource({
    stream: () => this.adminAccess.fetchCurrentUser(),
  });

  protected logOut(): void {
    const showCurrentUser = (): void => {
      this.currentUser.reload();
    };
    this.adminAccess
      .logOut()
      .subscribe({ next: showCurrentUser, error: showCurrentUser });
  }
}
