import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { AuthenticationService } from '../../../core/api/auth/services';
import { SubmitState } from '../../../shared/forms/submit-state';
import { fieldError } from '../../../shared/forms/validation';

@Component({
  selector: 'app-forgot-password',
  imports: [ReactiveFormsModule, RouterLink, MatButtonModule, MatFormFieldModule, MatInputModule],
  templateUrl: './forgot-password.html',
  styleUrl: '../auth.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ForgotPassword {
  private readonly api = inject(AuthenticationService);

  protected readonly form = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
  });
  protected readonly submit = new SubmitState();
  protected readonly sent = signal(false);
  protected readonly fieldError = fieldError;

  protected async send(): Promise<void> {
    const done = await this.submit.run(this.form, () =>
      this.api.forgotPassword({ body: this.form.getRawValue() }),
    );
    this.sent.set(done);
  }
}
