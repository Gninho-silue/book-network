import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { BookResponse } from '../../../../services/models/book-response';
import { PageResponseBookResponse } from '../../../../services/models/page-response-book-response';
import { BookService } from '../../../../services/services/book.service';
import { errorMessage } from '../../../../shared/http-error';
import { LoadStateComponent, LoadStatus } from '../../../../shared/load-state/load-state.component';
import { NoticeComponent } from '../../../../shared/notice/notice.component';
import { PaginationComponent } from '../../../../shared/pagination/pagination.component';
import { BookCardComponent } from '../../components/book-card/book-card.component';

@Component({
  selector: 'app-book-list',
  imports: [BookCardComponent, LoadStateComponent, NoticeComponent, PaginationComponent],
  templateUrl: './book-list.component.html'
})
export class BookListComponent implements OnInit {
  bookResponse: PageResponseBookResponse = { totalPages: 0 };
  page = 0;
  readonly size = 10;
  status: LoadStatus = 'loading';
  loadError = '';
  message = '';
  level: 'success' | 'error' = 'success';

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
    this.bookService.findAllBooks({ page, size: this.size }).subscribe({
      next: books => {
        this.bookResponse = books;
        this.status = 'ready';
      },
      error: err => {
        this.loadError = errorMessage(err, 'The books could not be loaded.');
        this.status = 'error';
      }
    });
  }

  borrowBook(book: BookResponse) {
    this.message = '';
    this.bookService.borrowBook({ 'book-id': book.id as number }).subscribe({
      next: () => {
        this.level = 'success';
        this.message = `You borrowed “${book.title}”.`;
      },
      error: err => {
        this.level = 'error';
        this.message = errorMessage(err, `“${book.title}” could not be borrowed.`);
      }
    });
  }

  displayDetails(book: BookResponse) {
    this.router.navigate(['books', 'details', book.id]);
  }
}
