import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';
import { Session } from '../../../core/auth/session';
import { Login } from './login';

describe('Login', () => {
  let login: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    login = vi.fn().mockResolvedValue(undefined);
    TestBed.configureTestingModule({
      imports: [Login],
      providers: [provideRouter([]), { provide: Session, useValue: { login } }],
    });
  });

  async function fill(email: string, password: string) {
    const fixture = TestBed.createComponent(Login);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    for (const [name, value] of [
      ['email', email],
      ['password', password],
    ]) {
      const input = element.querySelector<HTMLInputElement>(`input[formControlName=${name}]`)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    }
    return { fixture, element };
  }

  it('signs in and goes to the requested page', async () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const { fixture, element } = await fill('jane@example.com', 'a-long-password');
    fixture.componentRef.setInput('returnUrl', '/accounts');
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    expect(login).toHaveBeenCalledWith({ email: 'jane@example.com', password: 'a-long-password' });
    expect(navigate).toHaveBeenCalledWith('/accounts');
  });

  it('does not call the API when the form is invalid', async () => {
    const { fixture, element } = await fill('not-an-email', '');
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    expect(login).not.toHaveBeenCalled();
  });

  it('shows the error returned by the server', async () => {
    login.mockRejectedValue(
      new HttpErrorResponse({ status: 401, error: { detail: 'Invalid email or password.' } }),
    );
    const { fixture, element } = await fill('jane@example.com', 'wrong-password');
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    fixture.detectChanges();
    expect(element.querySelector('[role=alert]')?.textContent).toContain(
      'Invalid email or password.',
    );
  });
});
