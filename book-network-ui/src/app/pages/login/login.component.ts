import { Component } from '@angular/core';
import {AuthenticationRequest} from '../../services/models/authentication-request';
import {NgForOf } from '@angular/common';
import {FormsModule} from '@angular/forms';
import {Router} from "@angular/router";
import {AuthenticationService} from '../../services/services/authentication.service';
import {TokenService} from '../../services/token/token.service';

@Component({
  selector: 'app-login',
  imports: [
    NgForOf,
    FormsModule
  ],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent {
  authRequest: AuthenticationRequest = { email: '', password: '' };
  errorMessages: any = {};
  constructor(
    private router: Router,
    private authService: AuthenticationService,
    private tokenService: TokenService,

  ) {}

  login() {
    this.errorMessages = {};
    this.authService.authenticate({
      body: this.authRequest
    }).subscribe({
      next: (res) => {
        this.tokenService.token = res.token as string;
        this.router.navigate(['books']);
      },
      error: (err) => {
        console.log(err);
        if (err.error.validationErrors) {

          err.error.validationErrors.forEach((valError: string) => {
            if (valError.toLowerCase().includes("email")) {
              this.errorMessages.email = this.errorMessages.email || [];
              this.errorMessages.email.push(valError);
            }
            else if (valError.toLowerCase().includes("password")) {
              this.errorMessages.password = this.errorMessages.password || [];
              this.errorMessages.password.push(valError);
            }
          });
        }
        else {
          this.errorMessages.error = this.errorMessages.error || []
          this.errorMessages.error.push(err.error.error);
        }
      }
    })
  }

  register() {
  this.router.navigate(['register'])
  }
}
