import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthenticationRequest } from '../../services/models/authentication-request';
import { AuthenticationService } from '../../services/services/authentication.service';
import { TokenService } from '../../services/token/token.service';
import { AuthLayoutComponent } from '../../shared/auth-layout/auth-layout.component';
import { errorMessage, fieldError, validationErrors } from '../../shared/http-error';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink, AuthLayoutComponent],
  templateUrl: './login.component.html'
})
export class LoginComponent implements OnInit {
  authRequest: AuthenticationRequest = { email: '', password: '' };
  emailError = '';
  passwordError = '';
  error = '';
  submitting = false;

  constructor(
    private router: Router,
    private route: ActivatedRoute,
    private authService: AuthenticationService,
    private tokenService: TokenService
  ) {}

  ngOnInit() {
    if (this.route.snapshot.queryParamMap.has('expired')) {
      this.error = 'Your session has expired. Log in again to continue.';
    }
  }

  login() {
    this.emailError = '';
    this.passwordError = '';
    this.error = '';
    this.submitting = true;
    this.authService.authenticate({ body: this.authRequest }).subscribe({
      next: (res) => {
        this.tokenService.token = res.token as string;
        // The router only opens pages of this application, so the parameter cannot lead to another site
        this.router.navigateByUrl(this.route.snapshot.queryParams['returnUrl'] ?? '/books');
      },
      error: (err) => {
        this.submitting = false;
        const messages = validationErrors(err);
        if (messages.length) {
          this.emailError = fieldError(messages, 'email');
          this.passwordError = fieldError(messages, 'password');
        } else {
          this.error = errorMessage(err, 'Login failed. Try again in a moment.');
        }
      }
    });
  }
}
