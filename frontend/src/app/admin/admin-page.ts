import { Component, computed, inject } from '@angular/core';
import { currentUserResource, isServerFailure } from '../access/current-user';
import { ServerFailure } from '../access/server-failure';
import { DriversDashboard } from '../drivers/drivers-dashboard';
import { StatusPanel } from '../status/status-panel';
import { AdminAccess } from './admin-access';
import { AdminLogin } from './admin-login';

@Component({
  selector: 'app-admin-page',
  imports: [AdminLogin, DriversDashboard, ServerFailure, StatusPanel],
  templateUrl: './admin-page.html',
  host: { class: 'block' },
})
export class AdminPage {
  private readonly adminAccess = inject(AdminAccess);

  protected readonly currentUser = currentUserResource();
  protected readonly isAdmin = computed(
    () =>
      this.currentUser.hasValue() && this.currentUser.value().role === 'admin',
  );

  protected readonly hasServerFailed = computed(() =>
    isServerFailure(this.currentUser.error()),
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
