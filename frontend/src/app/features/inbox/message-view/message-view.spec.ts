import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { MessagesService } from '../../../core/api/mail/services';
import { MessageView } from './message-view';

describe('MessageView', () => {
  let api: Record<string, ReturnType<typeof vi.fn>>;

  beforeEach(() => {
    api = {
      getInboxMessage: vi.fn().mockResolvedValue({
        id: 'm1',
        accountId: 'a1',
        fromName: 'Alice',
        fromAddress: 'alice@example.com',
        toAddresses: 'jane@example.com',
        subject: 'Hello',
        htmlBody: '<p>Hi <b>Jane</b></p>',
        seen: false,
      }),
      updateInboxMessage: vi.fn().mockResolvedValue(undefined),
    };
    TestBed.configureTestingModule({
      imports: [MessageView],
      providers: [provideRouter([]), { provide: MessagesService, useValue: api }],
    });
  });

  async function open() {
    const fixture = TestBed.createComponent(MessageView);
    fixture.componentRef.setInput('id', 'm1');
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture;
  }

  it('marks an unread message as read when it is opened', async () => {
    await open();
    expect(api['updateInboxMessage']).toHaveBeenCalledWith({ id: 'm1', body: { seen: true } });
  });

  it('renders the HTML body in a sandboxed frame that blocks remote content', async () => {
    const element = (await open()).nativeElement as HTMLElement;
    const frame = element.querySelector('iframe')!;
    expect(frame.getAttribute('sandbox')).not.toContain('allow-scripts');
    expect(frame.getAttribute('sandbox')).not.toContain('allow-same-origin');
    expect(frame.srcdoc).toContain('<p>Hi <b>Jane</b></p>');
    expect(frame.srcdoc).toContain("default-src 'none'");
  });

  it('prepares a reply to the sender from the same account', async () => {
    const element = (await open()).nativeElement as HTMLElement;
    const reply = [...element.querySelectorAll('a')].find((link) =>
      link.textContent?.includes('Reply'),
    )!;
    const url = new URL(reply.getAttribute('href')!, 'http://localhost');
    expect(url.pathname).toBe('/compose');
    expect(Object.fromEntries(url.searchParams)).toEqual({
      accountId: 'a1',
      to: 'alice@example.com',
      subject: 'Re: Hello',
    });
  });

  it('shows plain text messages without a frame', async () => {
    api['getInboxMessage'].mockResolvedValue({ id: 'm1', textBody: 'Plain text', seen: true });
    const element = (await open()).nativeElement as HTMLElement;
    expect(element.querySelector('iframe')).toBeNull();
    expect(element.querySelector('pre')?.textContent).toContain('Plain text');
    expect(api['updateInboxMessage']).not.toHaveBeenCalled();
  });

  it('marks the message as unread and goes back to the inbox', async () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const fixture = await open();
    const element = fixture.nativeElement as HTMLElement;
    [...element.querySelectorAll('button')]
      .find((button) => button.textContent?.includes('unread'))!
      .click();
    await fixture.whenStable();
    expect(api['updateInboxMessage']).toHaveBeenLastCalledWith({ id: 'm1', body: { seen: false } });
    expect(navigate).toHaveBeenCalledWith('/inbox');
  });
});
