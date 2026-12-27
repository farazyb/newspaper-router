import { Component, inject, input, output } from '@angular/core';
import { ErrorMessage } from '../messages/error-message';
import { Spinner } from '../messages/spinner';
import { DriverInviteLink, Drivers } from './drivers';
import { PendingAction } from './pending-action';

@Component({
  selector: 'app-new-link-button',
  imports: [ErrorMessage, Spinner],
  template: `
    <button
      type="button"
      class="button button-secondary w-full whitespace-nowrap lg:h-auto lg:min-h-11 lg:w-auto lg:bg-transparent lg:p-0 lg:text-secondary lg:text-mute lg:underline lg:underline-offset-3"
      [attr.aria-label]="'New link for ' + driverCode()"
      [disabled]="newLink.isRunning()"
      (click)="makeNewLink()"
    >
      @if (newLink.isRunning()) {
        <app-spinner class="absolute" />
      }
      <span [class.opacity-0]="newLink.isRunning()">New link</span>
    </button>
    @if (newLink.errorMessage()) {
      <app-error-message class="order-last w-0 min-w-full lg:justify-end">{{
        newLink.errorMessage()
      }}</app-error-message>
    }
  `,
  host: { class: 'contents' },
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
