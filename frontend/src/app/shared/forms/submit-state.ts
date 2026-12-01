import { signal } from '@angular/core';
import { FormGroup } from '@angular/forms';
import { toProblem } from '../../core/http/problem';

/** Pending flag and error message for a form that calls the API, with server field errors mapped to controls. */
export class SubmitState {
  readonly pending = signal(false);
  readonly error = signal<string | null>(null);

  async run(form: FormGroup, action: () => Promise<void>): Promise<boolean> {
    if (form.invalid) {
      form.markAllAsTouched();
      return false;
    }
    this.pending.set(true);
    this.error.set(null);
    try {
      await action();
      return true;
    } catch (error) {
      const problem = toProblem(error);
      for (const [field, message] of Object.entries(problem.fieldErrors)) {
        form.get(field)?.setErrors({ server: message });
      }
      this.error.set(problem.message);
      return false;
    } finally {
      this.pending.set(false);
    }
  }
}
