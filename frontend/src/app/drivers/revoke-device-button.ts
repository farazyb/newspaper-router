import {
  afterNextRender,
  Component,
  computed,
  ElementRef,
  Injector,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { ConfirmStep } from './confirm-step';
import { Drivers } from './drivers';
import { PendingAction } from './pending-action';
import { describeUserAgent, nameDevice } from './user-agent';

@Component({
  selector: 'app-revoke-device-button',
  imports: [ConfirmStep],
  template: `
    @if (isAsking()) {
      <app-confirm-step
        confirmLabel="Revoke device"
        pendingLabel="Revoking…"
        [question]="question()"
        [action]="revoke"
        (confirmed)="revokeDevice()"
        (cancelled)="cancel()"
      />
    } @else {
      <button
        #revokeButton
        type="button"
        class="text-button"
        [attr.aria-label]="label()"
        (click)="isAsking.set(true)"
      >
        Revoke
      </button>
    }
  `,
  host: { '[class]': 'isAsking() ? "basis-full py-2" : ""' },
})
export class RevokeDeviceButton {
  private readonly drivers = inject(Drivers);
  private readonly injector = inject(Injector);
  private readonly revokeButton =
    viewChild<ElementRef<HTMLButtonElement>>('revokeButton');

  readonly driverCode = input.required<string>();
  readonly driverName = input.required<string>();
  readonly deviceId = input.required<number>();
  readonly userAgent = input.required<string>();
  readonly position = input.required<number>();
  readonly revoked = output();

  protected readonly isAsking = signal(false);
  protected readonly label = computed(
    () =>
      `Revoke device ${String(this.position())} (${describeUserAgent(this.userAgent())}) of ${this.driverCode()}`,
  );
  protected readonly question = computed(
    () =>
      `Revoke ${nameDevice(this.userAgent())} of ${this.driverName()}? This device loses access at once.`,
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

  protected cancel(): void {
    this.isAsking.set(false);
    this.revoke.errorMessage.set('');
    afterNextRender(
      () => {
        this.revokeButton()?.nativeElement.focus();
      },
      { injector: this.injector },
    );
  }
}
