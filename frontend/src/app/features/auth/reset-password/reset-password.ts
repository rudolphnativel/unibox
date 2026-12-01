import { ChangeDetectionStrategy, Component, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { AuthenticationService } from '../../../core/api/auth/services';
import { SubmitState } from '../../../shared/forms/submit-state';
import {
  fieldError,
  matchingFields,
  PASSWORD_MAX_LENGTH,
  PASSWORD_MIN_LENGTH,
} from '../../../shared/forms/validation';

@Component({
  selector: 'app-reset-password',
  imports: [ReactiveFormsModule, RouterLink, MatButtonModule, MatFormFieldModule, MatInputModule],
  templateUrl: './reset-password.html',
  styleUrl: '../auth.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ResetPassword {
  private readonly api = inject(AuthenticationService);

  readonly token = input<string>();

  protected readonly form = inject(NonNullableFormBuilder).group(
    {
      newPassword: [
        '',
        [
          Validators.required,
          Validators.minLength(PASSWORD_MIN_LENGTH),
          Validators.maxLength(PASSWORD_MAX_LENGTH),
        ],
      ],
      confirmation: ['', Validators.required],
    },
    { validators: matchingFields('newPassword', 'confirmation') },
  );
  protected readonly submit = new SubmitState();
  protected readonly changed = signal(false);
  protected readonly fieldError = fieldError;
  protected readonly minLength = PASSWORD_MIN_LENGTH;

  protected async save(): Promise<void> {
    const token = this.token();
    if (!token) {
      this.submit.error.set('This link is invalid or has expired.');
      return;
    }
    const { newPassword } = this.form.getRawValue();
    const done = await this.submit.run(this.form, () =>
      this.api.resetPassword({ body: { token, newPassword } }),
    );
    this.changed.set(done);
  }
}
