import { ChangeDetectionStrategy, Component, input } from '@angular/core';

/** Temporary content for routes whose feature is not built yet. */
@Component({
  selector: 'app-page-placeholder',
  template: `
    <section>
      <h2>{{ title() }}</h2>
      <p>{{ description() }}</p>
    </section>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PagePlaceholder {
  readonly title = input.required<string>();
  readonly description = input('');
}
