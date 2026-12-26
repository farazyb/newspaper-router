import { Component, computed, inject, input, output } from '@angular/core';
import { ConfirmStep } from './confirm-step';
import { Driver, Drivers } from './drivers';
import { PendingAction } from './pending-action';

@Component({
  selector: 'app-delete-driver-confirm',
  imports: [ConfirmStep],
  template: `
    <app-confirm-step
      confirmLabel="Delete driver"
      pendingLabel="Deleting…"
      [question]="question()"
      [action]="deletion"
      (confirmed)="deleteDriver()"
      (cancelled)="cancelled.emit()"
    />
  `,
  host: { class: 'block' },
})
export class DeleteDriverConfirm {
  private readonly drivers = inject(Drivers);

  readonly driver = input.required<Driver>();
  readonly deleted = output();
  readonly cancelled = output();

  protected readonly question = computed(
    () =>
      `Delete ${this.driver().name} (${this.driver().code})? Their devices lose access at once. This cannot be undone.`,
  );
  protected readonly deletion = new PendingAction(
    'Could not delete the driver. Try again.',
  );

  protected deleteDriver(): void {
    this.deletion.run(this.drivers.deleteDriver(this.driver().code), () => {
      this.deleted.emit();
    });
  }
}
