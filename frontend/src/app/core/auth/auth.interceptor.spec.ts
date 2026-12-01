import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { authInterceptor } from './auth.interceptor';
import { Session } from './session';

describe('authInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  let token: string | null;
  let refresh: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    token = 'access-1';
    refresh = vi.fn(async () => {
      token = 'access-2';
      return true;
    });
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: Session, useValue: { accessToken: () => token, refresh } },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('adds the bearer token to API calls', () => {
    http.get('/api/v1/messages').subscribe();
    const call = backend.expectOne('/api/v1/messages');
    expect(call.request.headers.get('Authorization')).toBe('Bearer access-1');
    call.flush([]);
  });

  it('does not add the token to public auth endpoints or other hosts', () => {
    http.post('/api/v1/auth/login', {}).subscribe();
    http.get('https://example.org/data').subscribe();
    expect(backend.expectOne('/api/v1/auth/login').request.headers.has('Authorization')).toBe(
      false,
    );
    expect(backend.expectOne('https://example.org/data').request.headers.has('Authorization')).toBe(
      false,
    );
  });

  it('refreshes the token once and retries after a 401', async () => {
    const result = new Promise((resolve) => http.get('/api/v1/messages').subscribe(resolve));
    backend.expectOne('/api/v1/messages').flush(null, { status: 401, statusText: 'Unauthorized' });
    await Promise.resolve();
    await Promise.resolve();
    const retry = backend.expectOne('/api/v1/messages');
    expect(retry.request.headers.get('Authorization')).toBe('Bearer access-2');
    retry.flush(['ok']);
    expect(await result).toEqual(['ok']);
    expect(refresh).toHaveBeenCalledTimes(1);
  });

  it('sends the user to the sign in page when the refresh fails', async () => {
    refresh.mockResolvedValue(false);
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    const failure = new Promise((resolve) =>
      http.get('/api/v1/messages').subscribe({ error: resolve }),
    );
    backend.expectOne('/api/v1/messages').flush(null, { status: 401, statusText: 'Unauthorized' });
    await failure;
    expect(navigate).toHaveBeenCalledWith(['/login'], { queryParams: { returnUrl: '/' } });
  });
});
