import { computed, inject, Injectable, signal } from '@angular/core';
import { AuthenticationService } from '../api/auth/services';
import { LoginRequest, TokenResponse, UserResponse } from '../api/auth/models';

/**
 * Holds the access token in memory only. The refresh token lives in an HttpOnly cookie
 * that scripts cannot read, so a reload restores the session through {@link restore}.
 */
@Injectable({ providedIn: 'root' })
export class Session {
  private readonly api = inject(AuthenticationService);
  private readonly token = signal<string | null>(null);
  private refreshing: Promise<boolean> | null = null;

  readonly user = signal<UserResponse | null>(null);
  readonly authenticated = computed(() => this.token() !== null);

  accessToken(): string | null {
    return this.token();
  }

  async login(credentials: LoginRequest): Promise<void> {
    this.accept(await this.api.login({ body: credentials }));
    await this.loadUser();
  }

  async restore(): Promise<void> {
    if (await this.refresh()) {
      await this.loadUser().catch(() => this.clear());
    }
  }

  /** Concurrent callers share one refresh call, so the rotating refresh token is used once. */
  refresh(): Promise<boolean> {
    this.refreshing ??= this.api
      .refresh()
      .then(
        (response) => {
          this.accept(response);
          return true;
        },
        () => {
          this.clear();
          return false;
        },
      )
      .finally(() => (this.refreshing = null));
    return this.refreshing;
  }

  async logout(): Promise<void> {
    try {
      await this.api.logout();
    } finally {
      this.clear();
    }
  }

  private async loadUser(): Promise<void> {
    this.user.set(await this.api.getCurrentUser());
  }

  private accept(response: TokenResponse): void {
    this.token.set(response.accessToken ?? null);
  }

  private clear(): void {
    this.token.set(null);
    this.user.set(null);
  }
}
