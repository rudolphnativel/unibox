import { TestBed } from '@angular/core/testing';
import { provideRouter, Router, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from './app.routes';

describe('App routes', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter(routes, withComponentInputBinding())],
    });
  });

  it('redirects the root to the inbox inside the shell', async () => {
    const harness = await RouterTestingHarness.create('/');
    expect(TestBed.inject(Router).url).toBe('/inbox');
    const element = harness.routeNativeElement as HTMLElement;
    expect(element.querySelector('h2')?.textContent).toContain('Inbox');
  });

  it('shows the not found page for unknown paths', async () => {
    const harness = await RouterTestingHarness.create('/missing');
    const element = harness.routeNativeElement as HTMLElement;
    expect(element.querySelector('h2')?.textContent).toContain('Page not found');
  });
});
