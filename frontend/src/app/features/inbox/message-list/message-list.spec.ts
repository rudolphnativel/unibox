import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MailAccountsService, MessagesService } from '../../../core/api/mail/services';
import { MessageList } from './message-list';

describe('MessageList', () => {
  let messages: Record<string, ReturnType<typeof vi.fn>>;
  let snackBar: { open: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    messages = {
      listInboxMessages: vi.fn().mockResolvedValue({
        content: [
          {
            id: 'm1',
            accountId: 'a1',
            fromName: 'Alice',
            fromAddress: 'alice@example.com',
            subject: 'Hello',
            preview: 'How are you?',
            seen: false,
            receivedAt: '2026-11-30T10:00:00Z',
          },
          { id: 'm2', accountId: 'a2', fromAddress: 'bob@example.com', subject: '', seen: true },
        ],
        totalElements: 2,
      }),
      syncInbox: vi.fn().mockResolvedValue({ newMessages: 3, errors: [{ accountId: 'a2' }] }),
    };
    snackBar = { open: vi.fn() };
    TestBed.configureTestingModule({
      imports: [MessageList],
      providers: [
        provideRouter([]),
        { provide: MessagesService, useValue: messages },
        {
          provide: MailAccountsService,
          useValue: {
            listMailAccounts: vi.fn().mockResolvedValue([
              { id: 'a1', label: 'Work' },
              { id: 'a2', label: 'Personal' },
            ]),
          },
        },
        { provide: MatSnackBar, useValue: snackBar },
      ],
    });
  });

  async function open() {
    const fixture = TestBed.createComponent(MessageList);
    fixture.detectChanges();
    await new Promise((resolve) => setTimeout(resolve));
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  it('lists the newest messages of every account first', async () => {
    const element = (await open()).nativeElement as HTMLElement;
    expect(messages['listInboxMessages']).toHaveBeenCalledWith({
      accountId: undefined,
      page: 0,
      size: 25,
      sort: ['receivedAt,desc'],
    });
    const rows = element.querySelectorAll('.message');
    expect(rows.length).toBe(2);
    expect(rows[0].classList).toContain('unread');
    expect(rows[0].textContent).toContain('Alice');
    expect(rows[0].textContent).toContain('Work');
    expect(rows[1].textContent).toContain('bob@example.com');
    expect(rows[1].textContent).toContain('(no subject)');
  });

  it('synchronises the accounts and reports the result', async () => {
    const fixture = await open();
    const element = fixture.nativeElement as HTMLElement;
    [...element.querySelectorAll('button')]
      .find((button) => button.textContent?.includes('Check for new mail'))!
      .click();
    await new Promise((resolve) => setTimeout(resolve));
    expect(messages['syncInbox']).toHaveBeenCalled();
    expect(snackBar.open).toHaveBeenCalledWith(
      '3 new messages, 1 account(s) could not be synchronised',
      'Close',
      { duration: 6000 },
    );
    expect(messages['listInboxMessages']).toHaveBeenCalledTimes(2);
  });
});
