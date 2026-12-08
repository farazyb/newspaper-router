import { Component, inject, input, output, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { DriverInviteLink, Drivers } from './drivers';

@Component({
  selector: 'app-new-link-button',
  template: `
    <button
      type="button"
      class="button button-secondary whitespace-nowrap"
      [attr.aria-label]="'New link for ' + driverCode()"
      [disabled]="isMaking()"
      (click)="makeNewLink()"
    >
      New link
    </button>
    @if (errorMessage()) {
      <p class="error" role="alert">{{ errorMessage() }}</p>
    }
  `,
  host: { class: 'flex flex-col gap-2 lg:items-end lg:text-right' },
})
export class NewLinkButton {
  private readonly drivers = inject(Drivers);

  readonly driverCode = input.required<string>();
  readonly made = output<DriverInviteLink>();

  protected readonly isMaking = signal(false);
  protected readonly errorMessage = signal('');

  protected makeNewLink(): void {
    this.isMaking.set(true);
    this.errorMessage.set('');
    this.drivers
      .makeNewLink(this.driverCode())
      .pipe(
        finalize(() => {
          this.isMaking.set(false);
        }),
      )
      .subscribe({
        next: (driver) => {
          this.made.emit(driver);
        },
        error: () => {
          this.errorMessage.set('Could not make a new link. Try again.');
        },
      });
  }
}
