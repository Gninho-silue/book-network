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
    return this.payload?.fullName ?? '';
  }

  /** True while the JWT is readable and has not expired. */
  get isValid(): boolean {
    const expiry = this.payload?.exp;
    return expiry !== undefined && expiry * 1000 > Date.now();
  }

  private get payload(): { fullName?: string; exp?: number } | null {
    const payload = this.token?.split('.')[1];
    if (!payload) {
      return null;
    }
    try {
      const binary = atob(payload.replace(/-/g, '+').replace(/_/g, '/'));
      const bytes = Uint8Array.from(binary, char => char.charCodeAt(0));
      return JSON.parse(new TextDecoder().decode(bytes));
    } catch {
      return null;
    }
  }
}
