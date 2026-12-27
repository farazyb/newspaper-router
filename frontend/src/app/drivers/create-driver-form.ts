import { Component, inject, output, signal } from '@angular/core';
import { form, FormField, required } from '@angular/forms/signals';
import { ErrorMessage } from '../messages/error-message';
import { Spinner } from '../messages/spinner';
import { DriverInviteLink, Drivers } from './drivers';
import { PendingAction } from './pending-action';

@Component({
  selector: 'app-create-driver-form',
  imports: [ErrorMessage, FormField, Spinner],
  templateUrl: './create-driver-form.html',
})
export class CreateDriverForm {
  private readonly drivers = inject(Drivers);

  readonly created = output<DriverInviteLink>();

  private readonly newDriver = signal({ name: '' });
  protected readonly driverForm = form(this.newDriver, (driver) => {
    required(driver.name);
  });
  protected readonly creation = new PendingAction(
    'Could not create the driver. Try again.',
  );

  protected createDriver(event: SubmitEvent): void {
    event.preventDefault();
    this.creation.run(
      this.drivers.createDriver(this.newDriver().name),
      (driver) => {
        this.newDriver.set({ name: '' });
        this.created.emit(driver);
      },
    );
  }
}
