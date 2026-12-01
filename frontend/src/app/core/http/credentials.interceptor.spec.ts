import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { credentialsInterceptor } from './credentials.interceptor';

describe('credentialsInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([credentialsInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('sends credentials to the API', () => {
    http.get('/api/v1/auth/me').subscribe();
    expect(backend.expectOne('/api/v1/auth/me').request.withCredentials).toBe(true);
  });

  it('does not send credentials elsewhere', () => {
    http.get('https://example.org/data').subscribe();
    expect(backend.expectOne('https://example.org/data').request.withCredentials).toBe(false);
  });
});
