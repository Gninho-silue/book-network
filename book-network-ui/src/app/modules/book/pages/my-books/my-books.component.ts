import {Component, OnInit} from '@angular/core';
import {BookCardComponent} from "../../components/book-card/book-card.component";
import {NgForOf } from "@angular/common";
import {PageResponseBookResponse} from '../../../../services/models/page-response-book-response';
import {BookService} from '../../../../services/services/book.service';
import {Router, RouterLink, RouterLinkActive} from '@angular/router';
import {BookResponse} from '../../../../services/models/book-response';

@Component({
  selector: 'app-my-books',
  imports: [
    BookCardComponent,
    NgForOf,
    RouterLinkActive,
    RouterLink
  ],
  templateUrl: './my-books.component.html',
  styleUrl: './my-books.component.scss'
})
export class MyBooksComponent implements OnInit {
  bookResponse: PageResponseBookResponse = {totalPages: 0};
  protected page = 0;
  private size = 5;

  constructor(
    private bookService: BookService,
    private router: Router,
  ) {
  }

  ngOnInit() {
    this.findAllBooks();
  }

  private findAllBooks() {
    this.bookService.findAllBooksByOwner({
      page: this.page,
      size: this.size
    }).subscribe({
      next: books => {
        this.bookResponse = books;
      }
    });
  }

  goToFirstPage() {
    if (this.page > 0) {
      this.page = 0;
      this.findAllBooks();
    }
  }

  goToPreviousPage() {
    if (this.page > 0) {
      this.page--;
      this.findAllBooks();
    }
  }

  goToPage(pageIndex: number) {
    if (pageIndex >= 0 && pageIndex < this.bookResponse.totalPages) {
      this.page = pageIndex;
      this.findAllBooks();
    }
  }

  goToNextPage() {
    if (!this.isLastPage) {
      this.page++;
      this.findAllBooks();
    }
  }

  goToLastPage() {
    if (!this.isLastPage) {
      this.page = (this.bookResponse.totalPages as number) - 1;
      this.findAllBooks();
    }
  }

  get isLastPage(): boolean {
    return this.page == this.bookResponse.totalPages as number - 1;
  }


  archivedBook(book: BookResponse) {
    this.bookService.updateBookArchivedStatus({
      'book-id': book.id as number
    }).subscribe({
      next: () => {
        book.archived = !book.archived;
      }
    })
  }

  shareBook(book: BookResponse) {
    this.bookService.updateBookShareableStatus({
      'book-id': book.id as number
    }).subscribe({
      next: () => {
        book.shareable = !book.shareable;
      }
    })
  }

  editBook(book: BookResponse) {
    this.router.navigate(['books', 'manage', book.id]);
  }
}
