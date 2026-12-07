import { Component, input } from '@angular/core';
import { CreatedDriver } from './drivers';

@Component({
  selector: 'app-invite-link-panel',
  template: '',
})
export class InviteLinkPanel {
  readonly driver = input.required<CreatedDriver>();
}
