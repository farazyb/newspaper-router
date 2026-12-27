import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { DriverMessage } from '../access/driver-message';
import { Spinner } from '../messages/spinner';
import { DriverAccess } from './driver-access';

type JoinState =
  | 'ready'
  | 'joining'
  | 'joined'
  | 'used'
  | 'expired'
  | 'invalid'
  | 'failed';

const ASK_FOR_NEW_LINK = 'Ask your admin for a new link.';
const JOIN_MESSAGES: Record<JoinState, { heading: string; text: string }> = {
  ready: {
    heading: 'You are invited',
    text: 'Using the Android app? Copy this link and paste it in the app.',
  },
  joining: { heading: 'Joining…', text: 'Setting up this browser.' },
  joined: { heading: 'You are in', text: 'Opening the home screen…' },
  used: { heading: 'Link already used', text: ASK_FOR_NEW_LINK },
  expired: { heading: 'Link expired', text: ASK_FOR_NEW_LINK },
  invalid: { heading: 'Link not valid', text: ASK_FOR_NEW_LINK },
  failed: {
    heading: 'Could not join',
    text: 'Check your connection and open the link again.',
  },
};
const REFUSED_STATES: Partial<Record<number, JoinState>> = {
  404: 'invalid',
  409: 'used',
  410: 'expired',
};

@Component({
  selector: 'app-join-page',
  imports: [DriverMessage, Spinner],
  template: `
    <app-driver-message [heading]="message().heading" [text]="message().text">
      @if (state() === 'ready') {
        <button
          type="button"
          class="button button-primary mt-6 sm:self-start"
          (click)="joinThisBrowser()"
        >
          Join on this browser
        </button>
      } @else if (state() === 'joining' || state() === 'joined') {
        <app-spinner class="mt-6 h-14 items-center sm:self-start" />
      }
    </app-driver-message>
  `,
})
export class JoinPage {
  private readonly driverAccess = inject(DriverAccess);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  private readonly code = this.route.snapshot.fragment ?? '';

  protected readonly state = signal<JoinState>(this.code ? 'ready' : 'invalid');
  protected readonly message = computed(() => JOIN_MESSAGES[this.state()]);

  protected joinThisBrowser(): void {
    this.state.set('joining');
    this.driverAccess.join(this.code).subscribe({
      next: () => {
        this.state.set('joined');
        void this.router.navigateByUrl('/', { replaceUrl: true });
      },
      error: (error: HttpErrorResponse) => {
        this.state.set(REFUSED_STATES[error.status] ?? 'failed');
      },
    });
  }
}
