import {
  afterNextRender,
  Component,
  ElementRef,
  inject,
  input,
  linkedSignal,
  output,
  viewChild,
} from '@angular/core';
import { form, FormField, pattern } from '@angular/forms/signals';
import { ErrorMessage } from '../messages/error-message';
import { Spinner } from '../messages/spinner';
import { Driver, Drivers } from './drivers';
import { PendingAction } from './pending-action';

@Component({
  selector: 'app-rename-driver-form',
  imports: [ErrorMessage, FormField, Spinner],
  template: `
    <form (submit)="renameDriver($event)">
      <label [for]="'driver-name-' + driver().code">
        New name for {{ driver().name }} ({{ driver().code }})
      </label>
      <div class="flex flex-wrap items-center gap-3">
        <input
          #nameInput
          type="text"
          autocomplete="off"
          class="min-w-0 flex-[1_1_220px]"
          [id]="'driver-name-' + driver().code"
          [formField]="nameForm.name"
        />
        <button
          type="submit"
          class="button button-secondary max-sm:flex-1"
          [disabled]="rename.isRunning() || nameForm().invalid()"
        >
          @if (rename.isRunning()) {
            <app-spinner />
          }
          {{ rename.isRunning() ? 'Saving…' : 'Save name' }}
        </button>
        <button type="button" class="text-button" (click)="cancelled.emit()">
          Cancel
        </button>
      </div>
      @if (rename.errorMessage()) {
        <app-error-message>{{ rename.errorMessage() }}</app-error-message>
      }
    </form>
  `,
})
export class RenameDriverForm {
  private readonly drivers = inject(Drivers);
  private readonly nameInput =
    viewChild.required<ElementRef<HTMLInputElement>>('nameInput');

  readonly driver = input.required<Driver>();
  readonly renamed = output();
  readonly cancelled = output();

  private readonly newName = linkedSignal(() => ({ name: this.driver().name }));
  protected readonly nameForm = form(this.newName, (driver) => {
    pattern(driver.name, /\S/);
  });
  protected readonly rename = new PendingAction(
    'Could not rename the driver. Try again.',
  );

  constructor() {
    afterNextRender(() => {
      this.nameInput().nativeElement.select();
    });
  }

  protected renameDriver(event: SubmitEvent): void {
    event.preventDefault();
    this.rename.run(
      this.drivers.renameDriver(this.driver().code, this.newName().name),
      () => {
        this.renamed.emit();
      },
    );
  }
}
