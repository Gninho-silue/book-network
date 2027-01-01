import { HttpErrorResponse } from '@angular/common/http';

/** Turns an API error into a sentence that can be shown to the user. */
export function errorMessage(error: HttpErrorResponse, fallback: string): string {
  if (error.status === 0) {
    return 'The server cannot be reached. Check your connection and try again.';
  }
  return errorBody(error)?.error ?? fallback;
}

/** Validation messages sent by the API, or an empty list. */
export function validationErrors(error: HttpErrorResponse): string[] {
  return errorBody(error)?.validationErrors ?? [];
}

/**
 * The message to show under a field. An empty field breaks several rules at once
 * ("required", "not blank", "too short"): "required" says it all.
 */
export function fieldError(messages: string[], field: string): string {
  const own = messages.filter(message => message.toLowerCase().includes(field.toLowerCase()));
  return own.find(message => message.includes('required')) ?? own[0] ?? '';
}

// Endpoints generated with a text response type give their JSON error as a string
function errorBody(error: HttpErrorResponse): { error?: string; validationErrors?: string[] } | null {
  if (typeof error.error !== 'string') {
    return error.error;
  }
  try {
    return JSON.parse(error.error);
  } catch {
    return null;
  }
}
