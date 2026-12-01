import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Session } from '../../../core/auth/session';
import { safeReturnUrl } from '../../../core/auth/safe-return-url';
import { SubmitState } from '../../../shared/forms/submit-state';
import { fieldError } from '../../../shared/forms/validation';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink, MatButtonModule, MatFormFieldModule, MatInputModule],
  templateUrl: './login.html',
  styleUrl: '../auth.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Login {
  private readonly session = inject(Session);
  private readonly router = inject(Router);

  readonly returnUrl = input<string>();

  protected readonly form = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    password: ['', [Validators.required, Validators.maxLength(128)]],
  });
  protected readonly submit = new SubmitState();
  protected readonly fieldError = fieldError;

  protected async signIn(): Promise<void> {
    const done = await this.submit.run(this.form, () =>
      this.session.login(this.form.getRawValue()),
    );
    if (done) {
      await this.router.navigateByUrl(safeReturnUrl(this.returnUrl()));
    }
  }
}
