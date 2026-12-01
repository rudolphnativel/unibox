import { FormControl, FormGroup } from '@angular/forms';
import { addressList, fieldError, matchingFields, parseAddresses } from './validation';

describe('form validation', () => {
  it('splits addresses on commas, semicolons and spaces', () => {
    expect(parseAddresses(' a@example.com, b@example.com;c@example.com  ')).toEqual([
      'a@example.com',
      'b@example.com',
      'c@example.com',
    ]);
  });

  it('reports the first invalid address', () => {
    const control = new FormControl('a@example.com, nope', addressList(5));
    control.markAsTouched();
    expect(fieldError(control)).toBe('nope is not a valid email address.');
  });

  it('limits the number of addresses', () => {
    const control = new FormControl('a@example.com b@example.com', addressList(1));
    expect(control.errors).toEqual({ tooManyAddresses: 1 });
  });

  it('flags a confirmation that does not match and clears it once fixed', () => {
    const group = new FormGroup(
      { password: new FormControl('one'), confirmation: new FormControl('two') },
      { validators: matchingFields('password', 'confirmation') },
    );
    expect(group.controls.confirmation.errors).toEqual({ mismatch: true });
    group.controls.confirmation.setValue('one');
    expect(group.controls.confirmation.errors).toBeNull();
  });
});
