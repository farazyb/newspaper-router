import { Component, inject, output, signal } from '@angular/core';
import { form, FormField, required } from '@angular/forms/signals';
import { finalize } from 'rxjs';
import { DriverInviteLink, Drivers } from './drivers';

@Component({
  selector: 'app-create-driver-form',
  imports: [FormField],
  templateUrl: './create-driver-form.html',
  styleUrl: './create-driver-form.css',
})
export class CreateDriverForm {
  private readonly drivers = inject(Drivers);

  readonly created = output<DriverInviteLink>();

  private readonly newDriver = signal({ name: '' });
  protected readonly driverForm = form(this.newDriver, (driver) => {
    required(driver.name);
  });
  protected readonly isCreating = signal(false);
  protected readonly errorMessage = signal('');

  protected createDriver(event: SubmitEvent): void {
    event.preventDefault();
    this.isCreating.set(true);
    this.errorMessage.set('');
    this.drivers
      .createDriver(this.newDriver().name)
      .pipe(
        finalize(() => {
          this.isCreating.set(false);
        }),
      )
      .subscribe({
        next: (driver) => {
          this.newDriver.set({ name: '' });
          this.created.emit(driver);
        },
        error: () => {
          this.errorMessage.set('Could not create the driver. Try again.');
        },
      });
  }
}
