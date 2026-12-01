import { HttpErrorResponse } from '@angular/common/http';
import { ProblemDetail } from '../api/auth/models';

export interface Problem {
  status: number;
  message: string;
  fieldErrors: Record<string, string>;
}

const UNREACHABLE = 'The server cannot be reached. Check your connection and try again.';
const UNEXPECTED = 'Something went wrong. Please try again.';

/** Turns an HTTP failure into a message the UI can show; the backend answers with RFC 9457 problem details. */
export function toProblem(error: unknown): Problem {
  if (!(error instanceof HttpErrorResponse)) {
    return { status: -1, message: UNEXPECTED, fieldErrors: {} };
  }
  if (error.status === 0) {
    return { status: 0, message: UNREACHABLE, fieldErrors: {} };
  }
  const body = error.error as ProblemDetail | null;
  if (body && typeof body === 'object') {
    return {
      status: error.status,
      message: body.detail ?? body.title ?? UNEXPECTED,
      fieldErrors: body.errors ?? {},
    };
  }
  return { status: error.status, message: UNEXPECTED, fieldErrors: {} };
}
