import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthenticationService } from '../../../core/api/auth/services';
import { Register } from './register';

describe('Register', () => {
  let register: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    register = vi.fn().mockResolvedValue(undefined);
    TestBed.configureTestingModule({
      imports: [Register],
      providers: [provideRouter([]), { provide: AuthenticationService, useValue: { register } }],
    });
  });

  function submit(password: string, confirmation: string) {
    const fixture = TestBed.createComponent(Register);
    fixture.detectChanges();
    const element = fixture.nativeElement as HTMLElement;
    const values: Record<string, string> = {
      email: 'jane@example.com',
      password,
      confirmation,
    };
    for (const [name, value] of Object.entries(values)) {
      const input = element.querySelector<HTMLInputElement>(`input[formControlName=${name}]`)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    }
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
    return { fixture, element };
  }

  it('creates the account and asks to confirm the email', async () => {
    const { fixture, element } = submit('a-long-password', 'a-long-password');
    await fixture.whenStable();
    fixture.detectChanges();
    expect(register).toHaveBeenCalledWith({
      body: { email: 'jane@example.com', password: 'a-long-password' },
    });
    expect(element.querySelector('[role=status]')?.textContent).toContain('Check your inbox');
  });

  it('rejects passwords that do not match', async () => {
    const { fixture, element } = submit('a-long-password', 'another-password');
    await fixture.whenStable();
    fixture.detectChanges();
    expect(register).not.toHaveBeenCalled();
    expect(element.textContent).toContain('The passwords do not match.');
  });

  it('rejects short passwords', async () => {
    const { fixture, element } = submit('short', 'short');
    await fixture.whenStable();
    fixture.detectChanges();
    expect(register).not.toHaveBeenCalled();
    expect(element.textContent).toContain('Use at least 12 characters.');
  });
});
