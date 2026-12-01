import { HttpInterceptorFn } from '@angular/common/http';

/** Sends the HttpOnly refresh cookie on same-origin API calls only. */
export const credentialsInterceptor: HttpInterceptorFn = (req, next) =>
  req.url.startsWith('/api/') ? next(req.clone({ withCredentials: true })) : next(req);
