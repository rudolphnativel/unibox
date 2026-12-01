import { ChangeDetectionStrategy, Component, inject, input, OnInit, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MailAccountResponse } from '../../../core/api/mail/models';
import { MailAccountsService, MessagesService } from '../../../core/api/mail/services';
import { toProblem } from '../../../core/http/problem';
import { SubmitState } from '../../../shared/forms/submit-state';
import { addressList, fieldError, parseAddresses } from '../../../shared/forms/validation';

const MAX_RECIPIENTS = 20;

@Component({
  selector: 'app-compose-form',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
  ],
  templateUrl: './compose-form.html',
  styleUrl: './compose-form.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ComposeForm implements OnInit {
  private readonly accountsApi = inject(MailAccountsService);
  private readonly messagesApi = inject(MessagesService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  /** Prefilled from the query string, for example by "Reply". */
  readonly accountId = input<string>();
  readonly to = input<string>();
  readonly subject = input<string>();

  protected readonly accounts = signal<MailAccountResponse[]>([]);
  protected readonly loadError = signal<string | null>(null);
  protected readonly submit = new SubmitState();
  protected readonly fieldError = fieldError;

  protected readonly form = inject(NonNullableFormBuilder).group({
    accountId: ['', Validators.required],
    to: ['', [Validators.required, addressList(MAX_RECIPIENTS)]],
    cc: ['', addressList(MAX_RECIPIENTS)],
    subject: [
      '',
      [Validators.required, Validators.maxLength(255), Validators.pattern(/^[^\r\n]*$/)],
    ],
    body: ['', [Validators.required, Validators.maxLength(100_000)]],
  });

  async ngOnInit(): Promise<void> {
    this.form.patchValue({ to: this.to() ?? '', subject: this.subject() ?? '' });
    try {
      const accounts = await this.accountsApi.listMailAccounts();
      this.accounts.set(accounts);
      const preferred = accounts.find((account) => account.id === this.accountId()) ?? accounts[0];
      this.form.patchValue({ accountId: preferred?.id ?? '' });
    } catch (error) {
      this.loadError.set(toProblem(error).message);
    }
  }

  protected async send(): Promise<void> {
    const value = this.form.getRawValue();
    const cc = parseAddresses(value.cc);
    const done = await this.submit.run(this.form, async () => {
      await this.messagesApi.sendMessage({
        body: {
          accountId: value.accountId,
          to: parseAddresses(value.to),
          cc: cc.length ? cc : undefined,
          subject: value.subject,
          body: value.body,
        },
      });
    });
    if (done) {
      this.snackBar.open('Message sent', 'Close', { duration: 4000 });
      await this.router.navigateByUrl('/compose/sent');
    }
  }
}
