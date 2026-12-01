import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { AuthenticationService } from '../../../core/api/auth/services';
import { VerifyEmail } from './verify-email';

describe('VerifyEmail', () => {
  let verifyEmail: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    verifyEmail = vi.fn().mockResolvedValue(undefined);
    TestBed.configureTestingModule({
      imports: [VerifyEmail],
      providers: [provideRouter([]), { provide: AuthenticationService, useValue: { verifyEmail } }],
    });
  });

  async function open(token?: string) {
    const fixture = TestBed.createComponent(VerifyEmail);
    if (token) {
      fixture.componentRef.setInput('token', token);
    }
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('confirms the email with the token from the link', async () => {
    const element = await open('abc');
    expect(verifyEmail).toHaveBeenCalledWith({ body: { token: 'abc' } });
    expect(element.querySelector('[role=status]')?.textContent).toContain('confirmed');
  });

  it('explains an expired link', async () => {
    verifyEmail.mockRejectedValue(
      new HttpErrorResponse({
        status: 400,
        error: { detail: 'This link is invalid or has expired.' },
      }),
    );
    const element = await open('old');
    expect(element.querySelector('[role=alert]')?.textContent).toContain('expired');
  });

  it('does not call the API without a token', async () => {
    const element = await open();
    expect(verifyEmail).not.toHaveBeenCalled();
    expect(element.querySelector('[role=alert]')).not.toBeNull();
  });
});
