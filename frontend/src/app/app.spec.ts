import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Session } from './core/auth/session';
import { routes } from './app.routes';

function setUp(authenticated: boolean): void {
  TestBed.configureTestingModule({
    providers: [
      provideRouter(routes, withComponentInputBinding()),
      {
        provide: Session,
        useValue: { authenticated: signal(authenticated), user: signal(null) },
      },
    ],
  });
}

function heading(harness: RouterTestingHarness): string | undefined {
  return (harness.routeNativeElement as HTMLElement).querySelector('h1')?.textContent ?? undefined;
}

describe('App routes', () => {
  it('redirects the root to the inbox inside the shell', async () => {
    setUp(true);
    const harness = await RouterTestingHarness.create('/');
    expect(TestBed.inject(Router).url).toBe('/inbox');
    expect(heading(harness)).toContain('Inbox');
  });

  it('shows the not found page for unknown paths', async () => {
    setUp(true);
    const harness = await RouterTestingHarness.create('/missing');
    expect(heading(harness)).toContain('Page not found');
  });

  it('sends anonymous visitors to the sign in page with a return URL', async () => {
    setUp(false);
    const harness = await RouterTestingHarness.create('/accounts');
    expect(TestBed.inject(Router).url).toBe('/login?returnUrl=%2Faccounts');
    expect(heading(harness)).toContain('Sign in');
  });

  it('keeps signed in users away from the sign in page', async () => {
    setUp(true);
    await RouterTestingHarness.create('/login');
    expect(TestBed.inject(Router).url).toBe('/inbox');
  });
});
