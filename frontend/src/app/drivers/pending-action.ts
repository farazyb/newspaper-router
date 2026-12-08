import { signal } from '@angular/core';
import { finalize, Observable } from 'rxjs';

/** One admin request at a time: whether it is running, and what to say when it fails. */
export class PendingAction {
  readonly isRunning = signal(false);
  readonly errorMessage = signal('');

  constructor(private readonly failureMessage: string) {}

  run<T>(request: Observable<T>, succeeded: (result: T) => void): void {
    this.isRunning.set(true);
    this.errorMessage.set('');
    request
      .pipe(
        finalize(() => {
          this.isRunning.set(false);
        }),
      )
      .subscribe({
        next: succeeded,
        error: () => {
          this.errorMessage.set(this.failureMessage);
        },
      });
  }
}
