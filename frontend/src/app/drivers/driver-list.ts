import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, input, output } from '@angular/core';
import { DriverDetails, DriverInviteLink } from './drivers';
import { NewLinkButton } from './new-link-button';
import { describeUserAgent } from './user-agent';

@Component({
  selector: 'app-driver-list',
  imports: [CurrencyPipe, DatePipe, DecimalPipe, NewLinkButton],
  templateUrl: './driver-list.html',
  styleUrl: './driver-list.css',
})
export class DriverList {
  readonly drivers = input.required<DriverDetails[]>();
  readonly newLinkMade = output<DriverInviteLink>();

  protected readonly describeUserAgent = describeUserAgent;
}
