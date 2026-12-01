import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  inject,
  input,
  OnInit,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import {
  ConnectionTestResponse,
  MailAccountRequest,
  MailProviderResponse,
} from '../../../core/api/mail/models';
import { MailAccountsService } from '../../../core/api/mail/services';
import { toProblem } from '../../../core/http/problem';
import { SubmitState } from '../../../shared/forms/submit-state';
import { fieldError } from '../../../shared/forms/validation';
import { ConnectionResult } from '../connection-result';

type Provider = MailAccountRequest['provider'];
type Security = MailAccountRequest['smtpSecurity'];

const HOSTNAME =
  /^(?=.{1,253}$)[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?(\.[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*$/;
const PORT = [Validators.required, Validators.min(1), Validators.max(65535)];

@Component({
  selector: 'app-account-form',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatExpansionModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    ConnectionResult,
  ],
  templateUrl: './account-form.html',
  styleUrl: './account-form.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AccountForm implements OnInit {
  private readonly api = inject(MailAccountsService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  /** Bound from the route; undefined when adding an account. */
  readonly id = input<string>();

  protected readonly securities: Security[] = ['SSL', 'STARTTLS', 'NONE'];
  protected readonly providers = signal<MailProviderResponse[]>([]);
  protected readonly editing = computed(() => !!this.id());
  protected readonly loadError = signal<string | null>(null);
  protected readonly testResult = signal<ConnectionTestResponse | null>(null);
  protected readonly testing = signal(false);
  protected readonly submit = new SubmitState();
  protected readonly fieldError = fieldError;

  protected readonly form = inject(NonNullableFormBuilder).group({
    provider: ['GMAIL' as Provider, Validators.required],
    label: ['', [Validators.required, Validators.maxLength(60)]],
    emailAddress: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    displayName: ['', Validators.maxLength(100)],
    username: ['', [Validators.required, Validators.maxLength(254)]],
    password: ['', Validators.maxLength(256)],
    smtpHost: ['', [Validators.required, Validators.pattern(HOSTNAME)]],
    smtpPort: [465, PORT],
    smtpSecurity: ['SSL' as Security, Validators.required],
    imapHost: ['', [Validators.required, Validators.pattern(HOSTNAME)]],
    imapPort: [993, PORT],
    imapSecurity: ['SSL' as Security, Validators.required],
  });

  protected readonly selectedProvider = signal<Provider>('GMAIL');
  protected readonly providerHelp = computed(
    () => this.providers().find((item) => item.id === this.selectedProvider())?.help,
  );

  async ngOnInit(): Promise<void> {
    const { provider, emailAddress, username, password } = this.form.controls;
    provider.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((value) => {
      this.selectedProvider.set(value);
      this.applyPreset(value);
    });
    emailAddress.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((value) => {
      if (username.pristine) {
        username.setValue(value);
      }
    });
    if (!this.editing()) {
      password.addValidators(Validators.required);
    }

    try {
      this.providers.set(await this.api.listMailProviders());
      const id = this.id();
      if (id) {
        const account = await this.api.getMailAccount({ id });
        this.form.patchValue({ ...account, password: '' }, { emitEvent: false });
        this.selectedProvider.set(account.provider ?? 'CUSTOM');
      } else {
        this.applyPreset(this.form.controls.provider.value);
      }
    } catch (error) {
      this.loadError.set(toProblem(error).message);
    }
  }

  protected async test(): Promise<void> {
    const id = this.id();
    const useSaved = id && !this.form.controls.password.value && this.form.pristine;
    if (!useSaved && this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.testing.set(true);
    this.testResult.set(null);
    this.submit.error.set(null);
    try {
      this.testResult.set(
        useSaved
          ? await this.api.testMailAccount({ id })
          : await this.api.testMailSettings({ body: this.request() }),
      );
    } catch (error) {
      this.submit.error.set(toProblem(error).message);
    } finally {
      this.testing.set(false);
    }
  }

  protected async save(): Promise<void> {
    const id = this.id();
    const done = await this.submit.run(this.form, async () => {
      if (id) {
        await this.api.updateMailAccount({ id, body: this.request() });
      } else {
        await this.api.createMailAccount({ body: this.request() });
      }
    });
    if (done) {
      await this.router.navigateByUrl('/accounts');
    }
  }

  private request(): MailAccountRequest {
    const value = this.form.getRawValue();
    return {
      ...value,
      displayName: value.displayName || undefined,
      password: value.password || undefined,
    };
  }

  private applyPreset(provider: Provider): void {
    const preset = this.providers().find((item) => item.id === provider);
    if (!preset || provider === 'CUSTOM') {
      return;
    }
    this.form.patchValue({
      smtpHost: preset.smtpHost,
      smtpPort: preset.smtpPort,
      smtpSecurity: preset.smtpSecurity,
      imapHost: preset.imapHost,
      imapPort: preset.imapPort,
      imapSecurity: preset.imapSecurity,
    });
  }
}
