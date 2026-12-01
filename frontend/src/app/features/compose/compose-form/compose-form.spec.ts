import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MailAccountsService, MessagesService } from '../../../core/api/mail/services';
import { ComposeForm } from './compose-form';

describe('ComposeForm', () => {
  let sendMessage: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    sendMessage = vi.fn().mockResolvedValue({ id: 's1' });
    TestBed.configureTestingModule({
      imports: [ComposeForm],
      providers: [
        provideRouter([]),
        { provide: MessagesService, useValue: { sendMessage } },
        {
          provide: MailAccountsService,
          useValue: {
            listMailAccounts: vi.fn().mockResolvedValue([
              { id: 'a1', label: 'Work', emailAddress: 'jane@work.example' },
              { id: 'a2', label: 'Personal', emailAddress: 'jane@gmail.com' },
            ]),
          },
        },
        { provide: MatSnackBar, useValue: { open: vi.fn() } },
      ],
    });
    vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  });

  async function open(query: Record<string, string> = {}) {
    const fixture = TestBed.createComponent(ComposeForm);
    for (const [name, value] of Object.entries(query)) {
      fixture.componentRef.setInput(name, value);
    }
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  function type(element: HTMLElement, name: string, value: string): void {
    const field = element.querySelector<HTMLInputElement | HTMLTextAreaElement>(
      `[formControlName=${name}]`,
    )!;
    field.value = value;
    field.dispatchEvent(new Event('input'));
  }

  async function submit(fixture: Awaited<ReturnType<typeof open>>) {
    const element = fixture.nativeElement as HTMLElement;
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
    fixture.detectChanges();
    return element;
  }

  it('sends the message from the first account by default', async () => {
    const fixture = await open();
    const element = fixture.nativeElement as HTMLElement;
    type(element, 'to', 'bob@example.com, carol@example.com');
    type(element, 'subject', 'Lunch');
    type(element, 'body', 'Tomorrow at noon?');
    await submit(fixture);

    expect(sendMessage).toHaveBeenCalledWith({
      body: {
        accountId: 'a1',
        to: ['bob@example.com', 'carol@example.com'],
        cc: undefined,
        subject: 'Lunch',
        body: 'Tomorrow at noon?',
      },
    });
    expect(TestBed.inject(Router).navigateByUrl).toHaveBeenCalledWith('/compose/sent');
  });

  it('prefills a reply from the query string', async () => {
    const fixture = await open({ accountId: 'a2', to: 'alice@example.com', subject: 'Re: Hello' });
    const element = fixture.nativeElement as HTMLElement;
    type(element, 'body', 'Thanks!');
    await submit(fixture);
    expect(sendMessage).toHaveBeenCalledWith({
      body: expect.objectContaining({
        accountId: 'a2',
        to: ['alice@example.com'],
        subject: 'Re: Hello',
      }),
    });
  });

  it('rejects an invalid recipient', async () => {
    const fixture = await open();
    const element = fixture.nativeElement as HTMLElement;
    type(element, 'to', 'bob@example.com, not-an-address');
    type(element, 'subject', 'Lunch');
    type(element, 'body', 'Hi');
    await submit(fixture);
    expect(sendMessage).not.toHaveBeenCalled();
    expect(element.textContent).toContain('not-an-address is not a valid email address.');
  });

  it('shows the quota error returned by the server', async () => {
    sendMessage.mockRejectedValue(
      new HttpErrorResponse({ status: 429, error: { detail: 'Hourly sending limit reached.' } }),
    );
    const fixture = await open();
    const element = fixture.nativeElement as HTMLElement;
    type(element, 'to', 'bob@example.com');
    type(element, 'subject', 'Lunch');
    type(element, 'body', 'Hi');
    await submit(fixture);
    expect(element.querySelector('[role=alert]')?.textContent).toContain(
      'Hourly sending limit reached.',
    );
  });
});
