import {
  afterNextRender,
  Component,
  ElementRef,
  input,
  output,
  viewChild,
} from '@angular/core';
import { ErrorMessage } from '../messages/error-message';
import { Spinner } from '../messages/spinner';
import { PendingAction } from './pending-action';

/** A question that takes the focus, with its confirm button and Cancel, before an action that cannot be undone. */
@Component({
  selector: 'app-confirm-step',
  imports: [ErrorMessage, Spinner],
  template: `
    <p #questionText tabindex="-1" class="wrap-anywhere">{{ question() }}</p>
    <div class="flex flex-wrap items-center gap-3">
      <button
        type="button"
        class="button button-secondary max-sm:flex-1"
        [disabled]="action().isRunning()"
        (click)="confirmed.emit()"
      >
        @if (action().isRunning()) {
          <app-spinner />
        }
        {{ action().isRunning() ? pendingLabel() : confirmLabel() }}
      </button>
      <button type="button" class="text-button" (click)="cancelled.emit()">
        Cancel
      </button>
    </div>
    @if (action().errorMessage()) {
      <app-error-message>{{ action().errorMessage() }}</app-error-message>
    }
  `,
  host: { class: 'flex flex-col gap-3' },
})
export class ConfirmStep {
  private readonly questionText =
    viewChild.required<ElementRef<HTMLElement>>('questionText');

  readonly question = input.required<string>();
  readonly confirmLabel = input.required<string>();
  readonly pendingLabel = input.required<string>();
  readonly action = input.required<PendingAction>();
  readonly confirmed = output();
  readonly cancelled = output();

  constructor() {
    afterNextRender(() => {
      this.questionText().nativeElement.focus();
    });
  }
}
