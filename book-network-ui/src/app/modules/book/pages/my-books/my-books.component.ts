import { Component, OnInit } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { BookResponse } from '../../../../services/models/book-response';
import { PageResponseBookResponse } from '../../../../services/models/page-response-book-response';
import { BookService } from '../../../../services/services/book.service';
import { errorMessage } from '../../../../shared/http-error';
import { LoadStateComponent, LoadStatus } from '../../../../shared/load-state/load-state.component';
import { NoticeComponent } from '../../../../shared/notice/notice.component';
import { PaginationComponent } from '../../../../shared/pagination/pagination.component';
import { BookCardComponent } from '../../components/book-card/book-card.component';

@Component({
  selector: 'app-my-books',
  imports: [BookCardComponent, LoadStateComponent, NoticeComponent, PaginationComponent, RouterLink],
  templateUrl: './my-books.component.html'
})
export class MyBooksComponent implements OnInit {
  bookResponse: PageResponseBookResponse = { totalPages: 0 };
  page = 0;
  readonly size = 10;
  status: LoadStatus = 'loading';
  loadError = '';
  actionError = '';

  constructor(
    private bookService: BookService,
    private router: Router
  ) {}

  ngOnInit() {
    this.load();
  }

  load(page = this.page) {
    this.page = page;
    this.status = 'loading';
    this.bookService.findAllBooksByOwner({ page, size: this.size }).subscribe({
      next: books => {
        this.bookResponse = books;
        this.status = 'ready';
      },
      error: err => {
        this.loadError = errorMessage(err, 'Your books could not be loaded.');
        this.status = 'error';
      }
    });
  }

  archivedBook(book: BookResponse) {
    this.actionError = '';
    this.bookService.updateBookArchivedStatus({ 'book-id': book.id as number }).subscribe({
      next: () => book.archived = !book.archived,
      error: err => this.showActionError(err, book)
    });
  }

  shareBook(book: BookResponse) {
    this.actionError = '';
    this.bookService.updateBookShareableStatus({ 'book-id': book.id as number }).subscribe({
      next: () => book.shareable = !book.shareable,
      error: err => this.showActionError(err, book)
    });
  }

  editBook(book: BookResponse) {
    this.router.navigate(['books', 'manage', book.id]);
  }

  displayDetails(book: BookResponse) {
    this.router.navigate(['books', 'details', book.id]);
  }

  private showActionError(err: HttpErrorResponse, book: BookResponse) {
    this.actionError = errorMessage(err, `“${book.title}” could not be updated.`);
  }
}
