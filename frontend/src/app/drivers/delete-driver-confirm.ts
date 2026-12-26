import {
  afterNextRender,
  Component,
  ElementRef,
  inject,
  input,
  output,
  viewChild,
} from '@angular/core';
import { ErrorMessage } from '../messages/error-message';
import { Driver, Drivers } from './drivers';
import { PendingAction } from './pending-action';

@Component({
  selector: 'app-delete-driver-confirm',
  imports: [ErrorMessage],
  template: `
    <p #question tabindex="-1">
      Delete {{ driver().name }} ({{ driver().code }})? Their devices lose
      access at once. This cannot be undone.
    </p>
    <div class="flex flex-wrap items-center gap-3">
      <button
        type="button"
        class="button button-secondary max-sm:flex-1"
        [disabled]="deletion.isRunning()"
        (click)="deleteDriver()"
      >
        {{ deletion.isRunning() ? 'Deleting…' : 'Delete driver' }}
      </button>
      <button type="button" class="text-button" (click)="cancelled.emit()">
        Cancel
      </button>
    </div>
    @if (deletion.errorMessage()) {
      <app-error-message>{{ deletion.errorMessage() }}</app-error-message>
    }
  `,
  host: { class: 'flex flex-col gap-3' },
})
export class DeleteDriverConfirm {
  private readonly drivers = inject(Drivers);
  private readonly question =
    viewChild.required<ElementRef<HTMLElement>>('question');

  readonly driver = input.required<Driver>();
  readonly deleted = output();
  readonly cancelled = output();

  protected readonly deletion = new PendingAction(
    'Could not delete the driver. Try again.',
  );

  constructor() {
    afterNextRender(() => {
      this.question().nativeElement.focus();
    });
  }

  protected deleteDriver(): void {
    this.deletion.run(this.drivers.deleteDriver(this.driver().code), () => {
      this.deleted.emit();
    });
  }
}
