import { Component, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { CurrentUserService } from '../access/current-user';
import { StatusPage } from '../status/status-page';
import { AskForInvite } from './ask-for-invite';

@Component({
  selector: 'app-home-page',
  imports: [AskForInvite, StatusPage],
  template: `
    @if (currentUser.hasValue()) {
      <app-status-page />
    } @else if (currentUser.error()) {
      <app-ask-for-invite />
    }
  `,
})
export class HomePage {
  private readonly currentUserService = inject(CurrentUserService);

  protected readonly currentUser = rxResource({
    stream: () => this.currentUserService.fetchCurrentUser(),
  });
}
