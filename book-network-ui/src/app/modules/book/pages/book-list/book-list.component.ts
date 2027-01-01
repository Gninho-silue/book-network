import { Component, OnInit } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { catchError, debounceTime, distinctUntilChanged, EMPTY, map, Subject, switchMap } from 'rxjs';
import { BookResponse } from '../../../../services/models/book-response';
import { PageResponseBookResponse } from '../../../../services/models/page-response-book-response';
import { BookService } from '../../../../services/services/book.service';
import { errorMessage } from '../../../../shared/http-error';
import { LoadStateComponent, LoadStatus } from '../../../../shared/load-state/load-state.component';
import { NoticeComponent } from '../../../../shared/notice/notice.component';
import { PaginationComponent } from '../../../../shared/pagination/pagination.component';
import { BookCardComponent } from '../../components/book-card/book-card.component';

const SEARCH_DELAY_MS = 300;

@Component({
  selector: 'app-book-list',
  imports: [BookCardComponent, LoadStateComponent, NoticeComponent, PaginationComponent],
  templateUrl: './book-list.component.html',
  styleUrl: './book-list.component.scss'
})
export class BookListComponent implements OnInit {
  bookResponse: PageResponseBookResponse = {};
  query = '';
  page = 0;
  readonly size = 10;
  status: LoadStatus = 'loading';
  loadError = '';
  message = '';
  level: 'success' | 'error' = 'success';

  private readonly typed = new Subject<string>();
  private readonly requests = new Subject<void>();

  constructor(
    private bookService: BookService,
    private router: Router
  ) {
    // switchMap drops the answer to an older request, so results always match the last one
    this.requests.pipe(
      switchMap(() => this.bookService.findAllBooks({ query: this.query, page: this.page, size: this.size }).pipe(
        catchError((err: HttpErrorResponse) => {
          this.loadError = errorMessage(err, 'The books could not be loaded.');
          this.status = 'error';
          return EMPTY;
        })
      )),
      takeUntilDestroyed()
    ).subscribe(books => {
      this.bookResponse = books;
      this.status = 'ready';
    });

    this.typed.pipe(
      debounceTime(SEARCH_DELAY_MS),
      map(text => text.trim()),
      distinctUntilChanged(),
      takeUntilDestroyed()
    ).subscribe(query => {
      // The current books stay on screen until the results arrive
      this.query = query;
      this.page = 0;
      this.requests.next();
    });
  }

  ngOnInit() {
    this.load();
  }

  load(page = this.page) {
    this.page = page;
    this.status = 'loading';
    this.requests.next();
  }

  search(event: Event) {
    this.typed.next((event.target as HTMLInputElement).value);
  }

  borrowBook(book: BookResponse) {
    this.message = '';
    this.bookService.borrowBook({ 'book-id': book.id as number }).subscribe({
      next: () => {
        book.available = false;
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
