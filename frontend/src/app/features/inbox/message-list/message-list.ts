import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  OnInit,
  signal,
} from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import {
  InboxMessageSummary,
  MailAccountResponse,
  SyncResponse,
} from '../../../core/api/mail/models';
import { MailAccountsService, MessagesService } from '../../../core/api/mail/services';
import { toProblem } from '../../../core/http/problem';
import { senderName } from '../sender';

const PAGE_SIZE = 25;

@Component({
  selector: 'app-message-list',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatPaginatorModule,
    MatProgressBarModule,
    MatSelectModule,
  ],
  templateUrl: './message-list.html',
  styleUrl: './message-list.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MessageList implements OnInit {
  private readonly messagesApi = inject(MessagesService);
  private readonly accountsApi = inject(MailAccountsService);
  private readonly snackBar = inject(MatSnackBar);

  protected readonly pageSize = PAGE_SIZE;
  protected readonly accounts = signal<MailAccountResponse[]>([]);
  protected readonly messages = signal<InboxMessageSummary[]>([]);
  protected readonly total = signal(0);
  protected readonly page = signal(0);
  protected readonly accountId = signal<string | undefined>(undefined);
  protected readonly loading = signal(true);
  protected readonly syncing = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly senderName = senderName;

  private readonly labels = computed(
    () => new Map(this.accounts().map((account) => [account.id, account.label])),
  );

  async ngOnInit(): Promise<void> {
    try {
      this.accounts.set(await this.accountsApi.listMailAccounts());
    } catch (error) {
      this.error.set(toProblem(error).message);
    }
    await this.load();
  }

  protected label(message: InboxMessageSummary): string | undefined {
    return this.labels().get(message.accountId);
  }

  protected async filter(accountId: string | undefined): Promise<void> {
    this.accountId.set(accountId);
    this.page.set(0);
    await this.load();
  }

  protected async changePage(event: PageEvent): Promise<void> {
    this.page.set(event.pageIndex);
    await this.load();
  }

  protected async sync(): Promise<void> {
    this.syncing.set(true);
    try {
      const result = await this.messagesApi.syncInbox();
      this.snackBar.open(this.describe(result), 'Close', { duration: 6000 });
      await this.load();
    } catch (error) {
      this.error.set(toProblem(error).message);
    } finally {
      this.syncing.set(false);
    }
  }

  private async load(): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    try {
      const page = await this.messagesApi.listInboxMessages({
        accountId: this.accountId(),
        page: this.page(),
        size: PAGE_SIZE,
        sort: ['receivedAt,desc'],
      });
      this.messages.set(page.content ?? []);
      this.total.set(page.totalElements ?? 0);
    } catch (error) {
      this.error.set(toProblem(error).message);
    } finally {
      this.loading.set(false);
    }
  }

  private describe(result: SyncResponse): string {
    const count = result.newMessages ?? 0;
    const received = count === 1 ? '1 new message' : `${count} new messages`;
    const failures = result.errors?.length ?? 0;
    return failures ? `${received}, ${failures} account(s) could not be synchronised` : received;
  }
}
