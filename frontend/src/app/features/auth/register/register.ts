import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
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
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink, MatButtonModule, MatFormFieldModule, MatInputModule],
  templateUrl: './register.html',
  styleUrl: '../auth.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Register {
  private readonly api = inject(AuthenticationService);

  protected readonly form = inject(NonNullableFormBuilder).group(
    {
      email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
      password: [
        '',
        [
          Validators.required,
          Validators.minLength(PASSWORD_MIN_LENGTH),
          Validators.maxLength(PASSWORD_MAX_LENGTH),
        ],
      ],
      confirmation: ['', Validators.required],
    },
    { validators: matchingFields('password', 'confirmation') },
  );
  protected readonly submit = new SubmitState();
  protected readonly registered = signal(false);
  protected readonly fieldError = fieldError;
  protected readonly minLength = PASSWORD_MIN_LENGTH;

  protected async create(): Promise<void> {
    const { email, password } = this.form.getRawValue();
    const done = await this.submit.run(this.form, () =>
      this.api.register({ body: { email, password } }),
    );
    this.registered.set(done);
  }
}
