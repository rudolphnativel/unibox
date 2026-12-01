import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

export const PASSWORD_MIN_LENGTH = 12;
export const PASSWORD_MAX_LENGTH = 128;

/** Group validator: the two controls must hold the same value. */
export function matchingFields(field: string, confirmation: string): ValidatorFn {
  return (group: AbstractControl): ValidationErrors | null => {
    const confirm = group.get(confirmation);
    if (!confirm) {
      return null;
    }
    const mismatch = group.get(field)?.value !== confirm.value;
    const others = { ...confirm.errors };
    delete others['mismatch'];
    confirm.setErrors(
      mismatch ? { ...others, mismatch: true } : Object.keys(others).length ? others : null,
    );
    return null;
  };
}

/** First error of a control as a readable message, or null when valid or untouched. */
export function fieldError(control: AbstractControl): string | null {
  const errors = control.errors;
  if (!errors || !control.touched) {
    return null;
  }
  if (errors['required']) return 'This field is required.';
  if (errors['email']) return 'Enter a valid email address.';
  if (errors['minlength']) return `Use at least ${errors['minlength'].requiredLength} characters.`;
  if (errors['maxlength']) return `Use at most ${errors['maxlength'].requiredLength} characters.`;
  if (errors['mismatch']) return 'The passwords do not match.';
  if (errors['server']) return errors['server'];
  return 'This value is not valid.';
}
