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
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MailAccountResponse, SentMessageResponse } from '../../../core/api/mail/models';
import { MailAccountsService, MessagesService } from '../../../core/api/mail/services';
import { toProblem } from '../../../core/http/problem';

const PAGE_SIZE = 25;

@Component({
  selector: 'app-sent-list',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatPaginatorModule,
    MatProgressBarModule,
  ],
  templateUrl: './sent-list.html',
  styleUrl: './sent-list.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SentList implements OnInit {
  private readonly messagesApi = inject(MessagesService);
  private readonly accountsApi = inject(MailAccountsService);

  protected readonly pageSize = PAGE_SIZE;
  protected readonly messages = signal<SentMessageResponse[]>([]);
  protected readonly accounts = signal<MailAccountResponse[]>([]);
  protected readonly total = signal(0);
  protected readonly page = signal(0);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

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

  protected label(message: SentMessageResponse): string | undefined {
    return this.labels().get(message.accountId);
  }

  protected async changePage(event: PageEvent): Promise<void> {
    this.page.set(event.pageIndex);
    await this.load();
  }

  private async load(): Promise<void> {
    this.loading.set(true);
    try {
      const page = await this.messagesApi.listSentMessages({
        page: this.page(),
        size: PAGE_SIZE,
        sort: ['sentAt,desc'],
      });
      this.messages.set(page.content ?? []);
      this.total.set(page.totalElements ?? 0);
    } catch (error) {
      this.error.set(toProblem(error).message);
    } finally {
      this.loading.set(false);
    }
  }
}
