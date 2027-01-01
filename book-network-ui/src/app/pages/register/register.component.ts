import { Component } from '@angular/core';
import {RegistrationRequest} from '../../services/models/registration-request';
import {FormsModule} from '@angular/forms';
import {NgForOf } from '@angular/common';
import {AuthenticationService} from '../../services/services/authentication.service';
import {Router} from "@angular/router";

@Component({
  selector: 'app-register',
  imports: [
    FormsModule,
    NgForOf,
  ],
  templateUrl: './register.component.html',
  styleUrl: './register.component.scss'
})
export class RegisterComponent {

  registerRequest: RegistrationRequest = { email: '', firstName: '', lastName: '', password: ''  };
  errorMessages: any = {};

  constructor(
    private router: Router,
    private authService: AuthenticationService


  ) {}


  register(){
    this.errorMessages = {};
    this.authService.register({
      body: this.registerRequest,
    }).subscribe({
      next: () => {
        this.router.navigate(['activate-account']);
      },
      error: (err) => {
        if (err.error.validationErrors) {

          err.error.validationErrors.forEach((err: string) => {
            if (err.toLowerCase().includes("firstname")) {
              this.errorMessages.firstName = this.errorMessages.firstName || [];
              this.errorMessages.firstName.push(err);
            }
            else if (err.toLowerCase().includes("lastname")) {
              this.errorMessages.lastName = this.errorMessages.lastName || [];
              this.errorMessages.lastName.push(err);
            }
            else if (err.toLowerCase().includes("email")) {
              this.errorMessages.email = this.errorMessages.email || [];
              this.errorMessages.email.push(err);
            }
            else if (err.toLowerCase().includes("password")) {
              this.errorMessages.password = this.errorMessages.password || [];
              this.errorMessages.password.push(err);
            }
          });
        }
      }
    })
  }

  login(){
    this.router.navigate(['login']);
  }
}
