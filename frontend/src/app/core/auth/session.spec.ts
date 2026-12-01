import { TestBed } from '@angular/core/testing';
import { AuthenticationService } from '../api/auth/services';
import { Session } from './session';

describe('Session', () => {
  let api: Record<string, ReturnType<typeof vi.fn>>;
  let session: Session;

  beforeEach(() => {
    api = {
      login: vi.fn().mockResolvedValue({ accessToken: 'access-1', expiresIn: 900 }),
      refresh: vi.fn().mockResolvedValue({ accessToken: 'access-2', expiresIn: 900 }),
      logout: vi.fn().mockResolvedValue(undefined),
      getCurrentUser: vi.fn().mockResolvedValue({ id: 'u1', email: 'jane@example.com' }),
    };
    TestBed.configureTestingModule({
      providers: [{ provide: AuthenticationService, useValue: api }],
    });
    session = TestBed.inject(Session);
  });

  it('keeps the access token and the user after login', async () => {
    await session.login({ email: 'jane@example.com', password: 'secret' });
    expect(session.authenticated()).toBe(true);
    expect(session.accessToken()).toBe('access-1');
    expect(session.user()?.email).toBe('jane@example.com');
  });

  it('shares one refresh call between concurrent callers', async () => {
    const results = await Promise.all([session.refresh(), session.refresh()]);
    expect(results).toEqual([true, true]);
    expect(api['refresh']).toHaveBeenCalledTimes(1);
    expect(session.accessToken()).toBe('access-2');
  });

  it('stays signed out when the refresh cookie is missing', async () => {
    api['refresh'].mockRejectedValue(new Error('401'));
    await session.restore();
    expect(session.authenticated()).toBe(false);
    expect(api['getCurrentUser']).not.toHaveBeenCalled();
  });

  it('forgets the token on logout even when the call fails', async () => {
    await session.login({ email: 'jane@example.com', password: 'secret' });
    api['logout'].mockRejectedValue(new Error('offline'));
    await expect(session.logout()).rejects.toThrow('offline');
    expect(session.authenticated()).toBe(false);
    expect(session.user()).toBeNull();
  });
});
