import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, input, output } from '@angular/core';
import { DriverActions } from './driver-actions';
import { DriverInviteLink, DriverOverview } from './drivers';
import { RevokeDeviceButton } from './revoke-device-button';
import { describeUserAgent } from './user-agent';

@Component({
  selector: 'app-driver-list',
  imports: [
    CurrencyPipe,
    DatePipe,
    DecimalPipe,
    DriverActions,
    RevokeDeviceButton,
  ],
  templateUrl: './driver-list.html',
  host: { class: 'block' },
})
export class DriverList {
  readonly drivers = input.required<DriverOverview[]>();
  readonly newLinkMade = output<DriverInviteLink>();
  readonly driverChanged = output();
  readonly deleted = output<string>();

  protected readonly describeUserAgent = describeUserAgent;
}
