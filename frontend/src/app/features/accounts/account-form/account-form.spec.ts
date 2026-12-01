import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { MailAccountsService } from '../../../core/api/mail/services';
import { AccountForm } from './account-form';

const GMAIL = {
  id: 'GMAIL',
  name: 'Gmail',
  help: 'Use an app password.',
  smtpHost: 'smtp.gmail.com',
  smtpPort: 465,
  smtpSecurity: 'SSL',
  imapHost: 'imap.gmail.com',
  imapPort: 993,
  imapSecurity: 'SSL',
};

const SAVED = {
  id: 'a1',
  label: 'Work',
  emailAddress: 'jane@example.com',
  displayName: 'Jane',
  provider: 'CUSTOM',
  username: 'jane',
  smtpHost: 'smtp.example.com',
  smtpPort: 587,
  smtpSecurity: 'STARTTLS',
  imapHost: 'imap.example.com',
  imapPort: 993,
  imapSecurity: 'SSL',
};

describe('AccountForm', () => {
  let api: Record<string, ReturnType<typeof vi.fn>>;

  beforeEach(() => {
    api = {
      listMailProviders: vi.fn().mockResolvedValue([GMAIL, { id: 'CUSTOM', name: 'Other' }]),
      getMailAccount: vi.fn().mockResolvedValue(SAVED),
      createMailAccount: vi.fn().mockResolvedValue({ id: 'a2' }),
      updateMailAccount: vi.fn().mockResolvedValue(SAVED),
      testMailSettings: vi
        .fn()
        .mockResolvedValue({ smtpOk: true, imapOk: false, imapError: 'Login failed' }),
      testMailAccount: vi.fn().mockResolvedValue({ smtpOk: true, imapOk: true }),
    };
    TestBed.configureTestingModule({
      imports: [AccountForm],
      providers: [provideRouter([]), { provide: MailAccountsService, useValue: api }],
    });
    vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  });

  async function open(id?: string) {
    const fixture = TestBed.createComponent(AccountForm);
    if (id) {
      fixture.componentRef.setInput('id', id);
    }
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  function type(element: HTMLElement, name: string, value: string): void {
    const input = element.querySelector<HTMLInputElement>(`input[formControlName=${name}]`)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  it('fills the server settings from the provider and creates the account', async () => {
    const fixture = await open();
    const element = fixture.nativeElement as HTMLElement;
    type(element, 'label', 'Personal');
    type(element, 'emailAddress', 'jane@gmail.com');
    type(element, 'password', 'app-password');
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    expect(api['createMailAccount']).toHaveBeenCalledWith({
      body: expect.objectContaining({
        provider: 'GMAIL',
        emailAddress: 'jane@gmail.com',
        username: 'jane@gmail.com',
        password: 'app-password',
        smtpHost: 'smtp.gmail.com',
        imapHost: 'imap.gmail.com',
      }),
    });
    expect(TestBed.inject(Router).navigateByUrl).toHaveBeenCalledWith('/accounts');
  });

  it('requires a password for a new account', async () => {
    const fixture = await open();
    const element = fixture.nativeElement as HTMLElement;
    type(element, 'label', 'Personal');
    type(element, 'emailAddress', 'jane@gmail.com');
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    expect(api['createMailAccount']).not.toHaveBeenCalled();
  });

  it('keeps the saved password when it is left empty on edit', async () => {
    const fixture = await open('a1');
    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelector<HTMLInputElement>('input[formControlName=label]')!.value).toBe(
      'Work',
    );
    type(element, 'label', 'Office');
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    const body = api['updateMailAccount'].mock.calls[0][0].body;
    expect(body.label).toBe('Office');
    expect(body.password).toBeUndefined();
    expect(body.smtpHost).toBe('smtp.example.com');
  });

  it('tests the saved account when nothing changed', async () => {
    const fixture = await open('a1');
    const element = fixture.nativeElement as HTMLElement;
    const testButton = [...element.querySelectorAll('button')].find((button) =>
      button.textContent?.includes('Test'),
    )!;
    testButton.click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(api['testMailAccount']).toHaveBeenCalledWith({ id: 'a1' });
    expect(element.textContent).toContain('Receiving (IMAP): connected');
  });

  it('tests the settings typed in the form', async () => {
    const fixture = await open();
    const element = fixture.nativeElement as HTMLElement;
    type(element, 'label', 'Personal');
    type(element, 'emailAddress', 'jane@gmail.com');
    type(element, 'password', 'wrong');
    const testButton = [...element.querySelectorAll('button')].find((button) =>
      button.textContent?.includes('Test'),
    )!;
    testButton.click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(api['testMailSettings']).toHaveBeenCalled();
    expect(element.textContent).toContain('Login failed');
  });
});
