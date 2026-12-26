import { Component, inject, input, output } from '@angular/core';
import { ErrorMessage } from '../messages/error-message';
import { DriverInviteLink, Drivers } from './drivers';
import { PendingAction } from './pending-action';

@Component({
  selector: 'app-new-link-button',
  imports: [ErrorMessage],
  template: `
    <button
      type="button"
      class="button button-secondary whitespace-nowrap"
      [attr.aria-label]="'New link for ' + driverCode()"
      [disabled]="newLink.isRunning()"
      (click)="makeNewLink()"
    >
      New link
    </button>
    @if (newLink.errorMessage()) {
      <app-error-message>{{ newLink.errorMessage() }}</app-error-message>
    }
  `,
  host: { class: 'flex flex-col gap-2 lg:items-end lg:text-right' },
})
export class NewLinkButton {
  private readonly drivers = inject(Drivers);

  readonly driverCode = input.required<string>();
  readonly made = output<DriverInviteLink>();

  protected readonly newLink = new PendingAction(
    'Could not make a new link. Try again.',
  );

  protected makeNewLink(): void {
    this.newLink.run(this.drivers.makeNewLink(this.driverCode()), (driver) => {
      this.made.emit(driver);
    });
  }
}
