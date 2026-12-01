import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { MailAccountsService, MessagesService } from '../../../core/api/mail/services';
import { SentList } from './sent-list';

describe('SentList', () => {
  it('lists the sent messages with their account', async () => {
    const listSentMessages = vi.fn().mockResolvedValue({
      content: [
        {
          id: 's1',
          accountId: 'a1',
          to: ['bob@example.com', 'carol@example.com'],
          subject: 'Lunch',
          sentAt: '2026-11-30T12:00:00Z',
        },
      ],
      totalElements: 1,
    });
    TestBed.configureTestingModule({
      imports: [SentList],
      providers: [
        provideRouter([]),
        { provide: MessagesService, useValue: { listSentMessages } },
        {
          provide: MailAccountsService,
          useValue: { listMailAccounts: vi.fn().mockResolvedValue([{ id: 'a1', label: 'Work' }]) },
        },
      ],
    });
    const fixture = TestBed.createComponent(SentList);
    fixture.detectChanges();
    await new Promise((resolve) => setTimeout(resolve));
    await fixture.whenStable();
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    expect(listSentMessages).toHaveBeenCalledWith({ page: 0, size: 25, sort: ['sentAt,desc'] });
    const row = element.querySelector('.message')!;
    expect(row.textContent).toContain('To bob@example.com, carol@example.com');
    expect(row.textContent).toContain('Lunch');
    expect(row.textContent).toContain('Work');
  });
});
