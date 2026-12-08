import {
  afterRenderEffect,
  Component,
  computed,
  ElementRef,
  input,
  linkedSignal,
  viewChild,
} from '@angular/core';
import { DriverInviteLink } from './drivers';
import { drawQrCode } from './qr-code';

@Component({
  selector: 'app-invite-link-panel',
  templateUrl: './invite-link-panel.html',
  host: {
    class: 'flex flex-col items-stretch gap-6 sm:flex-row sm:items-start',
  },
})
export class InviteLinkPanel {
  readonly driver = input.required<DriverInviteLink>();
  private readonly heading =
    viewChild.required<ElementRef<HTMLElement>>('heading');

  protected readonly canShare = 'share' in navigator;
  protected readonly qrCode = computed(() =>
    drawQrCode(this.driver().invite_link),
  );
  protected readonly isCopied = linkedSignal({
    source: this.driver,
    computation: () => false,
  });

  constructor() {
    afterRenderEffect(() => {
      this.driver();
      this.heading().nativeElement.focus();
    });
  }

  protected copyLink(): void {
    navigator.clipboard.writeText(this.driver().invite_link).then(
      () => {
        this.isCopied.set(true);
      },
      () => undefined,
    );
  }

  protected shareLink(): void {
    navigator.share({ url: this.driver().invite_link }).catch(() => undefined);
  }
}
