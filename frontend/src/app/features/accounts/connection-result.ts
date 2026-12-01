import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { ConnectionTestResponse } from '../../core/api/mail/models';

@Component({
  selector: 'app-connection-result',
  imports: [MatIconModule],
  template: `
    <ul class="result" aria-label="Connection test">
      @for (line of lines(); track line.name) {
        <li [class.ok]="line.ok" [class.ko]="!line.ok">
          <mat-icon aria-hidden="true">{{ line.ok ? 'check_circle' : 'error' }}</mat-icon>
          <span
            >{{ line.name }}:
            {{ line.ok ? 'connected' : (line.error ?? 'connection failed') }}</span
          >
        </li>
      }
    </ul>
  `,
  styles: `
    .result {
      list-style: none;
      margin: 8px 0 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: 4px;
    }
    li {
      display: flex;
      align-items: center;
      gap: 6px;
    }
    .ok mat-icon {
      color: var(--mat-sys-primary);
    }
    .ko mat-icon {
      color: var(--mat-sys-error);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ConnectionResult {
  readonly result = input.required<ConnectionTestResponse>();

  protected lines() {
    const result = this.result();
    return [
      { name: 'Sending (SMTP)', ok: !!result.smtpOk, error: result.smtpError },
      { name: 'Receiving (IMAP)', ok: !!result.imapOk, error: result.imapError },
    ];
  }
}
