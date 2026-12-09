import { Component, computed, inject, input, output } from '@angular/core';
import { Drivers } from './drivers';
import { PendingAction } from './pending-action';

@Component({
  selector: 'app-revoke-device-button',
  template: `
    <button
      type="button"
      class="text-button"
      [attr.aria-label]="label()"
      [disabled]="revoke.isRunning()"
      (click)="revokeDevice()"
    >
      Revoke
    </button>
    @if (revoke.errorMessage()) {
      <p class="error" role="alert">{{ revoke.errorMessage() }}</p>
    }
  `,
  host: { class: 'flex flex-col items-start' },
})
export class RevokeDeviceButton {
  private readonly drivers = inject(Drivers);

  readonly driverCode = input.required<string>();
  readonly deviceId = input.required<number>();
  readonly deviceName = input.required<string>();
  readonly position = input.required<number>();
  readonly revoked = output();

  protected readonly label = computed(
    () =>
      `Revoke device ${String(this.position())} (${this.deviceName()}) of ${this.driverCode()}`,
  );
  protected readonly revoke = new PendingAction(
    'Could not revoke the device. Try again.',
  );

  protected revokeDevice(): void {
    this.revoke.run(
      this.drivers.revokeDevice(this.driverCode(), this.deviceId()),
      () => {
        this.revoked.emit();
      },
    );
  }
}
