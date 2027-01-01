import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CodeInputModule } from 'angular-code-input';
import { AuthenticationService } from '../../services/services/authentication.service';
import { AuthLayoutComponent } from '../../shared/auth-layout/auth-layout.component';
import { errorMessage } from '../../shared/http-error';

@Component({
  selector: 'app-activate-account',
  imports: [CodeInputModule, RouterLink, AuthLayoutComponent],
  templateUrl: './activate-account.component.html',
  styleUrl: './activate-account.component.scss'
})
export class ActivateAccountComponent {
  state: 'form' | 'checking' | 'activated' | 'failed' = 'form';
  message = '';

  constructor(private authService: AuthenticationService) {}

  onCodeCompleted(token: string) {
    this.state = 'checking';
    this.authService.confirm({ token }).subscribe({
      next: () => this.state = 'activated',
      error: (err) => {
        this.state = 'failed';
        this.message = errorMessage(err, 'The code could not be checked. Try again in a moment.');
      }
    });
  }
}
