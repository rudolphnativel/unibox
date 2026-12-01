const DEFAULT_URL = '/inbox';

/** Accepts only paths inside the application, to prevent open redirects. */
export function safeReturnUrl(value: string | null | undefined): string {
  if (!value || !value.startsWith('/') || value.startsWith('//') || value.includes('\\')) {
    return DEFAULT_URL;
  }
  return value;
}
