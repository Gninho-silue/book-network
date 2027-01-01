import { Component } from '@angular/core';
import { BookCoverComponent } from '../book-cover/book-cover.component';

/** Frame shared by the login, registration and activation pages. */
@Component({
  selector: 'app-auth-layout',
  imports: [BookCoverComponent],
  template: `
    <div class="intro">
      <p class="brand">Book Social Network</p>
      <p class="pitch">Lend the books you have finished. Borrow the ones you have not.</p>
      <div class="books" aria-hidden="true">
        <app-book-cover title="Things Fall Apart" author="Chinua Achebe" />
        <app-book-cover title="The Left Hand of Darkness" author="Ursula K. Le Guin" />
        <app-book-cover title="Kindred" author="Octavia E. Butler" />
      </div>
    </div>
    <main><ng-content /></main>
  `,
  styleUrl: './auth-layout.component.scss'
})
export class AuthLayoutComponent {
}
