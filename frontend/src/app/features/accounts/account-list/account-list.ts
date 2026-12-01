import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ConnectionTestResponse, MailAccountResponse } from '../../../core/api/mail/models';
import { MailAccountsService } from '../../../core/api/mail/services';
import { toProblem } from '../../../core/http/problem';
import { ConfirmDialog, ConfirmDialogData } from '../../../shared/ui/confirm-dialog';
import { ConnectionResult } from '../connection-result';

@Component({
  selector: 'app-account-list',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatProgressBarModule,
    ConnectionResult,
  ],
  templateUrl: './account-list.html',
  styleUrl: './account-list.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AccountList implements OnInit {
  private readonly api = inject(MailAccountsService);
  private readonly dialog = inject(MatDialog);

  protected readonly accounts = signal<MailAccountResponse[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly testing = signal<string | null>(null);
  protected readonly results = signal<Record<string, ConnectionTestResponse>>({});

  async ngOnInit(): Promise<void> {
    await this.load();
  }

  protected async test(account: MailAccountResponse): Promise<void> {
    const id = account.id!;
    this.testing.set(id);
    this.error.set(null);
    try {
      const result = await this.api.testMailAccount({ id });
      this.results.update((current) => ({ ...current, [id]: result }));
    } catch (error) {
      this.error.set(toProblem(error).message);
    } finally {
      this.testing.set(null);
    }
  }

  protected async remove(account: MailAccountResponse): Promise<void> {
    const data: ConfirmDialogData = {
      title: 'Remove this account?',
      message: `${account.emailAddress} and its synchronised messages will be removed from Unibox. Nothing is deleted on the mail server.`,
      confirm: 'Remove',
    };
    const confirmed = await firstValueFrom(this.dialog.open(ConfirmDialog, { data }).afterClosed());
    if (!confirmed) {
      return;
    }
    try {
      await this.api.deleteMailAccount({ id: account.id! });
      this.accounts.update((list) => list.filter((item) => item.id !== account.id));
    } catch (error) {
      this.error.set(toProblem(error).message);
    }
  }

  private async load(): Promise<void> {
    this.loading.set(true);
    try {
      this.accounts.set(await this.api.listMailAccounts());
    } catch (error) {
      this.error.set(toProblem(error).message);
    } finally {
      this.loading.set(false);
    }
  }
}
