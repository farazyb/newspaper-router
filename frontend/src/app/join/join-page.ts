import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { DriverMessage } from '../access/driver-message';
import { DriverAccess } from './driver-access';

type JoinState =
  | 'joining'
  | 'joined'
  | 'used'
  | 'expired'
  | 'invalid'
  | 'failed';

const ASK_FOR_NEW_LINK = 'Ask your admin for a new link.';
const JOIN_MESSAGES: Record<JoinState, { heading: string; text: string }> = {
  joining: { heading: 'Joining…', text: 'Setting up this phone.' },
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
  imports: [DriverMessage],
  template: `
    <app-driver-message [heading]="message().heading" [text]="message().text" />
  `,
})
export class JoinPage implements OnInit {
  private readonly driverAccess = inject(DriverAccess);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  private readonly state = signal<JoinState>('joining');
  protected readonly message = computed(() => JOIN_MESSAGES[this.state()]);

  ngOnInit(): void {
    this.joinWithCodeFromAddress();
  }

  private joinWithCodeFromAddress(): void {
    this.driverAccess.join(this.route.snapshot.fragment ?? '').subscribe({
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
