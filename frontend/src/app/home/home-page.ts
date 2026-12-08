import { Component } from '@angular/core';
import { currentUserResource } from '../access/current-user';
import { DriverMessage } from '../access/driver-message';
import { StatusPage } from '../status/status-page';

@Component({
  selector: 'app-home-page',
  imports: [DriverMessage, StatusPage],
  template: `
    @if (currentUser.hasValue()) {
      <app-status-page />
    } @else if (currentUser.error()) {
      <app-driver-message
        heading="Ask your admin for an invite link"
        text="Open the link once on this phone and you are in."
      />
    }
  `,
})
export class HomePage {
  protected readonly currentUser = currentUserResource();
}
