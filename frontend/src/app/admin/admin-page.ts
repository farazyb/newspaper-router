import { Component, computed, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { currentUserResource, isServerFailure } from '../access/current-user';
import { ServerFailure } from '../access/server-failure';
import { LoadingMessage } from '../messages/loading-message';
import { Spinner } from '../messages/spinner';
import { DriversDashboard } from '../drivers/drivers-dashboard';
import { StatusPanel } from '../status/status-panel';
import { AdminAccess } from './admin-access';
import { AdminLogin } from './admin-login';

@Component({
  selector: 'app-admin-page',
  imports: [
    AdminLogin,
    DriversDashboard,
    LoadingMessage,
    ServerFailure,
    Spinner,
    StatusPanel,
  ],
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

  private readonly isLoggingOut = signal(false);
  protected readonly isLeaving = computed(
    () => this.isLoggingOut() || this.currentUser.isLoading(),
  );

  protected logOut(): void {
    this.isLoggingOut.set(true);
    const showCurrentUser = (): void => {
      this.currentUser.reload();
    };
    this.adminAccess
      .logOut()
      .pipe(
        finalize(() => {
          this.isLoggingOut.set(false);
        }),
      )
      .subscribe({ next: showCurrentUser, error: showCurrentUser });
  }
}
