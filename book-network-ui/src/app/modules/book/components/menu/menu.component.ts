import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { TokenService } from '../../../../services/token/token.service';

@Component({
  selector: 'app-menu',
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './menu.component.html',
  styleUrl: './menu.component.scss'
})
export class MenuComponent {
  private readonly tokenService = inject(TokenService);
  private readonly router = inject(Router);

  readonly links = [
    { path: '/books', label: 'Browse', exact: true },
    { path: '/books/my-books', label: 'My books', exact: false },
    { path: '/books/my-borrowed-books', label: 'Borrowed books', exact: false },
    { path: '/books/my-returned-books', label: 'Returned books', exact: false }
  ];
  readonly userName = this.tokenService.fullName;
  open = false;

  logout() {
    this.tokenService.clear();
    this.router.navigate(['login']);
  }
}
