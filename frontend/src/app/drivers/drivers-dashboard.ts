import { Component, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { CreateDriverForm } from './create-driver-form';
import { DriverList } from './driver-list';
import { CreatedDriver, Drivers } from './drivers';
import { InviteLinkPanel } from './invite-link-panel';

@Component({
  selector: 'app-drivers-dashboard',
  imports: [CreateDriverForm, DriverList, InviteLinkPanel],
  templateUrl: './drivers-dashboard.html',
  styleUrl: './drivers-dashboard.css',
})
export class DriversDashboard {
  private readonly drivers = inject(Drivers);

  protected readonly driverList = rxResource({
    stream: () => this.drivers.listDrivers(),
  });
  protected readonly createdDriver = signal<CreatedDriver | undefined>(
    undefined,
  );

  protected showCreatedDriver(driver: CreatedDriver): void {
    this.createdDriver.set(driver);
    this.driverList.reload();
  }
}
