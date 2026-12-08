import { Component, computed, inject } from '@angular/core';
import { currentUserResource } from '../access/current-user';
import { DriversDashboard } from '../drivers/drivers-dashboard';
import { AdminAccess } from './admin-access';
import { AdminLogin } from './admin-login';

@Component({
  selector: 'app-admin-page',
  imports: [AdminLogin, DriversDashboard],
  templateUrl: './admin-page.html',
  styleUrl: './admin-page.css',
})
export class AdminPage {
  private readonly adminAccess = inject(AdminAccess);

  protected readonly currentUser = currentUserResource();
  protected readonly isAdmin = computed(
    () =>
      this.currentUser.hasValue() && this.currentUser.value().role === 'admin',
  );

  protected logOut(): void {
    const showCurrentUser = (): void => {
      this.currentUser.reload();
    };
    this.adminAccess
      .logOut()
      .subscribe({ next: showCurrentUser, error: showCurrentUser });
  }
}
