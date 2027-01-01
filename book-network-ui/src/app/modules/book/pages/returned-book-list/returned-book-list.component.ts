import { Component, OnInit } from '@angular/core';
import { BorrowedBookResponse } from '../../../../services/models/borrowed-book-response';
import { PageResponseBorrowedBookResponse } from '../../../../services/models/page-response-borrowed-book-response';
import { BookService } from '../../../../services/services/book.service';
import { errorMessage } from '../../../../shared/http-error';
import { LoadStateComponent, LoadStatus } from '../../../../shared/load-state/load-state.component';
import { NoticeComponent } from '../../../../shared/notice/notice.component';
import { PaginationComponent } from '../../../../shared/pagination/pagination.component';
import { RatingComponent } from '../../components/rating/rating.component';

@Component({
  selector: 'app-returned-book-list',
  imports: [LoadStateComponent, NoticeComponent, PaginationComponent, RatingComponent],
  templateUrl: './returned-book-list.component.html'
})
export class ReturnedBookListComponent implements OnInit {
  returnedBooks: PageResponseBorrowedBookResponse = { totalPages: 0 };
  page = 0;
  readonly size = 10;
  status: LoadStatus = 'loading';
  loadError = '';
  message = '';
  level: 'success' | 'error' = 'success';

  constructor(private bookService: BookService) {}

  ngOnInit() {
    this.load();
  }

  load(page = this.page) {
    this.page = page;
    this.status = 'loading';
    this.bookService.findAllReturnedBooks({ page, size: this.size }).subscribe({
      next: resp => {
        this.returnedBooks = resp;
        this.status = 'ready';
      },
      error: err => {
        this.loadError = errorMessage(err, 'The loans of your books could not be loaded.');
        this.status = 'error';
      }
    });
  }

  approveBookReturn(book: BorrowedBookResponse) {
    this.message = '';
    this.bookService.approvedReturnBorrowBook({ 'book-id': book.id as number }).subscribe({
      next: () => {
        this.level = 'success';
        this.message = `Return of “${book.title}” approved.`;
        this.load();
      },
      error: err => {
        this.level = 'error';
        this.message = errorMessage(err, `The return of “${book.title}” could not be approved.`);
      }
    });
  }
}
