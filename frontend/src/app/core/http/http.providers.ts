import { EnvironmentProviders } from '@angular/core';
import {
  provideHttpClient,
  withFetch,
  withInterceptors,
  withXsrfConfiguration,
} from '@angular/common/http';
import { authInterceptor } from '../auth/auth.interceptor';
import { credentialsInterceptor } from './credentials.interceptor';

/**
 * The API is served from the same origin (dev proxy or ingress), so the generated
 * clients keep their default empty root URL.
 */
export function provideApiHttp(): EnvironmentProviders {
  return provideHttpClient(
    withFetch(),
    withXsrfConfiguration({ cookieName: 'XSRF-TOKEN', headerName: 'X-XSRF-TOKEN' }),
    withInterceptors([credentialsInterceptor, authInterceptor]),
  );
}
