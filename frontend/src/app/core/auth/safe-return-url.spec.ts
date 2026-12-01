import { safeReturnUrl } from './safe-return-url';

describe('safeReturnUrl', () => {
  it('keeps paths inside the application', () => {
    expect(safeReturnUrl('/accounts?tab=1')).toBe('/accounts?tab=1');
  });

  it.each([undefined, '', 'https://evil.example', '//evil.example', '/\\evil.example', 'inbox'])(
    'falls back to the inbox for %s',
    (value) => {
      expect(safeReturnUrl(value)).toBe('/inbox');
    },
  );
});
