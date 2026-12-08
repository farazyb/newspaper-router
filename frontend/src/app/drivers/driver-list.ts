import { Component, input, output } from '@angular/core';
import { Driver, DriverInviteLink } from './drivers';
import { NewLinkButton } from './new-link-button';

@Component({
  selector: 'app-driver-list',
  imports: [NewLinkButton],
  templateUrl: './driver-list.html',
  styleUrl: './driver-list.css',
})
export class DriverList {
  readonly drivers = input.required<Driver[]>();
  readonly newLinkMade = output<DriverInviteLink>();
}
