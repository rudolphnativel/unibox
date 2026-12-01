import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';

@Component({
  selector: 'app-auth-layout',
  imports: [RouterOutlet, MatCardModule, MatIconModule],
  template: `
    <main class="page">
      <mat-card class="card" appearance="outlined">
        <div class="brand">
          <mat-icon aria-hidden="true">all_inbox</mat-icon>
          <span>Unibox</span>
        </div>
        <router-outlet />
      </mat-card>
    </main>
  `,
  styles: `
    .page {
      min-height: 100%;
      display: grid;
      place-items: center;
      padding: 24px;
      box-sizing: border-box;
    }
    .card {
      width: min(420px, 100%);
      padding: 32px;
      box-sizing: border-box;
    }
    .brand {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 16px;
      font: var(--mat-sys-title-large);
      color: var(--mat-sys-primary);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AuthLayout {}
