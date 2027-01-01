import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { RegistrationRequest } from '../../services/models/registration-request';
import { AuthenticationService } from '../../services/services/authentication.service';
import { AuthLayoutComponent } from '../../shared/auth-layout/auth-layout.component';
import { errorMessage, fieldError, validationErrors } from '../../shared/http-error';

type FieldName = keyof RegistrationRequest;

@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink, AuthLayoutComponent],
  templateUrl: './register.component.html'
})
export class RegisterComponent {
  readonly fields: { name: FieldName; label: string; type: string; autocomplete: string; hint?: string }[] = [
    { name: 'firstName', label: 'First name', type: 'text', autocomplete: 'given-name' },
    { name: 'lastName', label: 'Last name', type: 'text', autocomplete: 'family-name' },
    { name: 'email', label: 'Email address', type: 'email', autocomplete: 'email', hint: 'We send your activation code here.' },
    { name: 'password', label: 'Password', type: 'password', autocomplete: 'new-password', hint: 'At least 8 characters.' }
  ];

  registerRequest: RegistrationRequest = { email: '', firstName: '', lastName: '', password: '' };
  fieldErrors: Partial<Record<FieldName, string>> = {};
  error = '';
  submitting = false;

  constructor(
    private router: Router,
    private authService: AuthenticationService
  ) {}

  register() {
    this.fieldErrors = {};
    this.error = '';
    this.submitting = true;
    this.authService.register({ body: this.registerRequest }).subscribe({
      next: () => this.router.navigate(['activate-account']),
      error: (err) => {
        this.submitting = false;
        const messages = validationErrors(err);
        if (messages.length) {
          // The API names the field in each message, e.g. "Firstname is required"
          for (const { name } of this.fields) {
            this.fieldErrors[name] = fieldError(messages, name);
          }
        } else {
          this.error = errorMessage(err, 'Your account could not be created. Try again in a moment.');
        }
      }
    });
  }
}
