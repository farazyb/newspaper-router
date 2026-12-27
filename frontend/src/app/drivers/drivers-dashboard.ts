import { Component, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { LoadFailure } from '../messages/load-failure';
import { LoadingMessage } from '../messages/loading-message';
import { Spinner } from '../messages/spinner';
import { RouteListsCard } from '../route-lists/route-lists-card';
import { CreateDriverForm } from './create-driver-form';
import { DriverList } from './driver-list';
import { DriverInviteLink, Drivers } from './drivers';
import { InviteLinkPanel } from './invite-link-panel';

@Component({
  selector: 'app-drivers-dashboard',
  imports: [
    CreateDriverForm,
    DriverList,
    InviteLinkPanel,
    LoadFailure,
    LoadingMessage,
    RouteListsCard,
    Spinner,
  ],
  templateUrl: './drivers-dashboard.html',
  host: { class: 'grid grid-cols-1 items-start gap-6 lg:grid-cols-2' },
})
export class DriversDashboard {
  private readonly drivers = inject(Drivers);

  protected readonly driverList = rxResource({
    stream: () => this.drivers.listDrivers(),
  });
  protected readonly shownInviteLink = signal<DriverInviteLink | undefined>(
    undefined,
  );

  protected showCreatedDriver(inviteLink: DriverInviteLink): void {
    this.shownInviteLink.set(inviteLink);
    this.driverList.reload();
  }

  protected forgetDriver(driverCode: string): void {
    if (this.shownInviteLink()?.code === driverCode) {
      this.shownInviteLink.set(undefined);
    }
    this.driverList.reload();
  }
}
