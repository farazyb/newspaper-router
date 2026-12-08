import { Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { CurrentUserService } from '../access/current-user';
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
  private readonly currentUserService = inject(CurrentUserService);

  protected readonly currentUser = rxResource({
    stream: () => this.currentUserService.fetchCurrentUser(),
  });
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
