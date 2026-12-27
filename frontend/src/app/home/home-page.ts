import { Component, computed } from '@angular/core';
import { currentUserResource, isServerFailure } from '../access/current-user';
import { DriverMessage } from '../access/driver-message';
import { ServerFailure } from '../access/server-failure';
import { LoadingMessage } from '../messages/loading-message';

@Component({
  selector: 'app-home-page',
  imports: [DriverMessage, LoadingMessage, ServerFailure],
  template: `
    @if (hasServerFailed()) {
      <app-server-failure
        [retrying]="currentUser.isLoading()"
        (retried)="currentUser.reload()"
      />
    } @else if (currentUser.error()) {
      <app-driver-message
        heading="Ask your admin for an invite link"
        text="Open the link once on this phone and you are in."
      />
    } @else if (currentUser.hasValue()) {
      <app-driver-message heading="Welcome" [text]="welcomeText()" />
    } @else {
      <app-loading-message class="driver-screen justify-center">
        <span class="sr-only">Loading…</span>
      </app-loading-message>
    }
  `,
})
export class HomePage {
  protected readonly currentUser = currentUserResource();
  protected readonly hasServerFailed = computed(() =>
    isServerFailure(this.currentUser.error()),
  );
  protected readonly welcomeText = computed(() => {
    const user = this.currentUser.value();
    return user?.role === 'driver'
      ? `You are joined as ${user.driver_code}. Use the Android app for your route lists.`
      : 'Your route tools will show up here.';
  });
}
