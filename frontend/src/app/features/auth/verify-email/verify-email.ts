import { ChangeDetectionStrategy, Component, inject, input, OnInit, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { AuthenticationService } from '../../../core/api/auth/services';
import { toProblem } from '../../../core/http/problem';

type Status = 'verifying' | 'verified' | 'failed';

@Component({
  selector: 'app-verify-email',
  imports: [RouterLink, MatButtonModule, MatProgressBarModule],
  templateUrl: './verify-email.html',
  styleUrl: '../auth.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class VerifyEmail implements OnInit {
  private readonly api = inject(AuthenticationService);

  readonly token = input<string>();

  protected readonly status = signal<Status>('verifying');
  protected readonly error = signal('');

  async ngOnInit(): Promise<void> {
    const token = this.token();
    if (!token) {
      this.fail('This link is invalid or has expired.');
      return;
    }
    try {
      await this.api.verifyEmail({ body: { token } });
      this.status.set('verified');
    } catch (error) {
      this.fail(toProblem(error).message);
    }
  }

  private fail(message: string): void {
    this.error.set(message);
    this.status.set('failed');
  }
}
