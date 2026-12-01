import {
  ChangeDetectionStrategy,
  Component,
  effect,
  ElementRef,
  input,
  viewChild,
} from '@angular/core';

/**
 * Shows the HTML of an email in a sandboxed frame without scripts and without
 * same-origin access. The backend has already sanitised the HTML; the sandbox and
 * the policy below are a second line of defence and block remote content (tracking pixels).
 */
const FRAME_POLICY =
  "default-src 'none'; img-src data: cid:; style-src 'unsafe-inline'; font-src data:";

@Component({
  selector: 'app-message-body',
  template: `
    @if (html()) {
      <iframe
        #frame
        class="html"
        sandbox="allow-popups allow-popups-to-escape-sandbox"
        title="Message content"
      ></iframe>
    } @else {
      <pre class="text">{{ text() || '(empty message)' }}</pre>
    }
  `,
  styles: `
    .html {
      width: 100%;
      min-height: 60vh;
      border: 0;
      background: #fff;
    }
    .text {
      margin: 0;
      white-space: pre-wrap;
      word-break: break-word;
      font: var(--mat-sys-body-large);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MessageBody {
  readonly html = input<string>();
  readonly text = input<string>();

  private readonly frame = viewChild<ElementRef<HTMLIFrameElement>>('frame');

  constructor() {
    effect(() => {
      const frame = this.frame()?.nativeElement;
      const html = this.html();
      if (frame && html) {
        frame.srcdoc =
          `<!doctype html><html><head><meta charset="utf-8">` +
          `<meta http-equiv="Content-Security-Policy" content="${FRAME_POLICY}">` +
          `<base target="_blank"></head><body>${html}</body></html>`;
      }
    });
  }
}
