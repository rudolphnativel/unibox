import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { MatDialog } from '@angular/material/dialog';
import { MailAccountsService } from '../../../core/api/mail/services';
import { AccountList } from './account-list';

describe('AccountList', () => {
  let api: Record<string, ReturnType<typeof vi.fn>>;
  let confirmed: boolean;

  beforeEach(() => {
    confirmed = true;
    api = {
      listMailAccounts: vi.fn().mockResolvedValue([
        { id: 'a1', label: 'Work', emailAddress: 'jane@example.com', provider: 'OVH' },
        { id: 'a2', label: 'Personal', emailAddress: 'jane@gmail.com', provider: 'GMAIL' },
      ]),
      testMailAccount: vi
        .fn()
        .mockResolvedValue({ smtpOk: false, smtpError: 'Authentication failed', imapOk: true }),
      deleteMailAccount: vi.fn().mockResolvedValue(undefined),
    };
    TestBed.configureTestingModule({
      imports: [AccountList],
      providers: [
        provideRouter([]),
        { provide: MailAccountsService, useValue: api },
        { provide: MatDialog, useValue: { open: () => ({ afterClosed: () => of(confirmed) }) } },
      ],
    });
  });

  async function open() {
    const fixture = TestBed.createComponent(AccountList);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  function button(element: HTMLElement, card: number, label: string): HTMLButtonElement {
    const cards = element.querySelectorAll('mat-card');
    return [...cards[card].querySelectorAll('button')].find((item) =>
      item.textContent?.includes(label),
    )!;
  }

  it('lists the accounts', async () => {
    const element = (await open()).nativeElement as HTMLElement;
    expect(element.querySelectorAll('mat-card').length).toBe(2);
    expect(element.textContent).toContain('jane@gmail.com');
  });

  it('shows the result of a connection test', async () => {
    const fixture = await open();
    const element = fixture.nativeElement as HTMLElement;
    button(element, 0, 'Test').click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(api['testMailAccount']).toHaveBeenCalledWith({ id: 'a1' });
    expect(element.textContent).toContain('Authentication failed');
  });

  it('removes an account once confirmed', async () => {
    const fixture = await open();
    const element = fixture.nativeElement as HTMLElement;
    button(element, 1, 'Remove').click();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(api['deleteMailAccount']).toHaveBeenCalledWith({ id: 'a2' });
    expect(element.querySelectorAll('mat-card').length).toBe(1);
  });

  it('keeps the account when the removal is cancelled', async () => {
    confirmed = false;
    const fixture = await open();
    button(fixture.nativeElement, 0, 'Remove').click();
    await fixture.whenStable();
    expect(api['deleteMailAccount']).not.toHaveBeenCalled();
  });
});
