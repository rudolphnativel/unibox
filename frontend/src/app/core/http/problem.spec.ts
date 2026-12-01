import { HttpErrorResponse } from '@angular/common/http';
import { toProblem } from './problem';

describe('toProblem', () => {
  it('reads the detail and field errors of a problem response', () => {
    const error = new HttpErrorResponse({
      status: 400,
      error: {
        title: 'Bad Request',
        detail: 'Invalid request',
        errors: { email: 'must be valid' },
      },
    });
    expect(toProblem(error)).toEqual({
      status: 400,
      message: 'Invalid request',
      fieldErrors: { email: 'must be valid' },
    });
  });

  it('explains when the server cannot be reached', () => {
    expect(toProblem(new HttpErrorResponse({ status: 0 })).message).toContain('cannot be reached');
  });

  it('falls back to a generic message', () => {
    expect(toProblem(new Error('boom')).message).toBe('Something went wrong. Please try again.');
  });
});
