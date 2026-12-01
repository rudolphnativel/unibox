import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  OnInit,
  signal,
} from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { InboxMessageDetail } from '../../../core/api/mail/models';
import { MessagesService } from '../../../core/api/mail/services';
import { toProblem } from '../../../core/http/problem';
import { senderName } from '../sender';
import { MessageBody } from './message-body';

@Component({
  selector: 'app-message-view',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    MessageBody,
  ],
  templateUrl: './message-view.html',
  styleUrl: './message-view.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MessageView implements OnInit {
  private readonly api = inject(MessagesService);
  private readonly router = inject(Router);

  readonly id = input.required<string>();

  protected readonly message = signal<InboxMessageDetail | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly sender = computed(() => {
    const message = this.message();
    return message ? senderName(message) : '';
  });
  protected readonly reply = computed(() => {
    const message = this.message();
    if (!message) {
      return {};
    }
    const subject = message.subject ?? '';
    return {
      accountId: message.accountId,
      to: message.fromAddress,
      subject: /^re:/i.test(subject) ? subject : `Re: ${subject}`,
    };
  });

  async ngOnInit(): Promise<void> {
    try {
      const message = await this.api.getInboxMessage({ id: this.id() });
      this.message.set(message);
      if (!message.seen) {
        await this.api.updateInboxMessage({ id: this.id(), body: { seen: true } });
        this.message.set({ ...message, seen: true });
      }
    } catch (error) {
      this.error.set(toProblem(error).message);
    }
  }

  protected async markUnread(): Promise<void> {
    try {
      await this.api.updateInboxMessage({ id: this.id(), body: { seen: false } });
      await this.router.navigateByUrl('/inbox');
    } catch (error) {
      this.error.set(toProblem(error).message);
    }
  }
}
