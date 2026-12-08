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
import { DeleteDriverConfirm } from './delete-driver-confirm';
import { Driver, DriverInviteLink } from './drivers';
import { NewLinkButton } from './new-link-button';
import { RenameDriverForm } from './rename-driver-form';

type Step = 'choosing' | 'renaming' | 'deleting';

@Component({
  selector: 'app-driver-actions',
  imports: [DeleteDriverConfirm, NewLinkButton, RenameDriverForm],
  template: `
    @switch (step()) {
      @case ('renaming') {
        <app-rename-driver-form
          [driver]="driver()"
          (renamed)="finishRenaming()"
          (cancelled)="cancel()"
        />
      }
      @case ('deleting') {
        <app-delete-driver-confirm
          [driver]="driver()"
          (deleted)="deleted.emit()"
          (cancelled)="cancel()"
        />
      }
      @default {
        <app-new-link-button
          [driverCode]="driver().code"
          (made)="newLinkMade.emit($event)"
        />
        <div class="flex gap-4 lg:justify-end">
          <button
            #renameButton
            type="button"
            class="text-button"
            [attr.aria-label]="'Rename ' + driver().code"
            (click)="step.set('renaming')"
          >
            Rename
          </button>
          <button
            #deleteButton
            type="button"
            class="text-button"
            [attr.aria-label]="'Delete driver ' + driver().code"
            (click)="step.set('deleting')"
          >
            Delete driver
          </button>
        </div>
      }
    }
  `,
  host: { '[class]': 'hostClass()' },
})
export class DriverActions {
  private readonly injector = inject(Injector);
  private readonly renameButton =
    viewChild<ElementRef<HTMLButtonElement>>('renameButton');
  private readonly deleteButton =
    viewChild<ElementRef<HTMLButtonElement>>('deleteButton');

  readonly driver = input.required<Driver>();
  readonly newLinkMade = output<DriverInviteLink>();
  readonly renamed = output();
  readonly deleted = output();

  protected readonly step = signal<Step>('choosing');
  protected readonly hostClass = computed(() =>
    this.step() === 'choosing'
      ? 'col-span-full flex flex-col gap-1 lg:col-span-1'
      : 'col-span-full',
  );

  protected finishRenaming(): void {
    this.step.set('choosing');
    this.renamed.emit();
  }

  protected cancel(): void {
    const trigger =
      this.step() === 'renaming' ? this.renameButton : this.deleteButton;
    this.step.set('choosing');
    afterNextRender(
      () => {
        trigger()?.nativeElement.focus();
      },
      { injector: this.injector },
    );
  }
}
