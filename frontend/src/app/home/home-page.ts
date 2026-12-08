import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed } from '@angular/core';
import { currentUserResource } from '../access/current-user';
import { DriverMessage } from '../access/driver-message';

@Component({
  selector: 'app-home-page',
  imports: [DriverMessage],
  template: `
    @if (hasNoSession()) {
      <app-driver-message
        heading="Ask your admin for an invite link"
        text="Open the link once on this phone and you are in."
      />
    } @else if (!currentUser.isLoading()) {
      <app-driver-message
        heading="Welcome"
        text="Your route tools will show up here."
      />
    }
  `,
})
export class HomePage {
  protected readonly currentUser = currentUserResource();
  protected readonly hasNoSession = computed(() => {
    const error = this.currentUser.error();
    return error instanceof HttpErrorResponse && error.status === 401;
  });
}
