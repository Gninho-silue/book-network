import { Injectable } from '@angular/core';

const STORAGE_KEY = 'token';

@Injectable({
  providedIn: 'root'
})
export class TokenService {

  set token(token: string) {
    localStorage.setItem(STORAGE_KEY, token);
  }

  get token(): string | null {
    return localStorage.getItem(STORAGE_KEY);
  }

  clear() {
    localStorage.removeItem(STORAGE_KEY);
  }

  /** Name carried by the JWT, for display only: the server is what verifies the token. */
  get fullName(): string {
    const payload = this.token?.split('.')[1];
    if (!payload) {
      return '';
    }
    try {
      const binary = atob(payload.replace(/-/g, '+').replace(/_/g, '/'));
      const bytes = Uint8Array.from(binary, char => char.charCodeAt(0));
      return JSON.parse(new TextDecoder().decode(bytes)).fullName ?? '';
    } catch {
      return '';
    }
  }
}
