import { Component, computed, inject } from '@angular/core';
import { currentUserResource } from '../access/current-user';
import { DriversDashboard } from '../drivers/drivers-dashboard';
import { StatusPanel } from '../status/status-panel';
import { AdminAccess } from './admin-access';
import { AdminLogin } from './admin-login';

@Component({
  selector: 'app-admin-page',
  imports: [AdminLogin, DriversDashboard, StatusPanel],
  templateUrl: './admin-page.html',
  host: {
    class: 'mx-auto block w-full max-w-6xl px-5 py-6 lg:px-8 lg:py-12',
  },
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
