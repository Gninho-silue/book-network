import {Component, OnInit} from '@angular/core';
import {NgForOf, NgIf} from '@angular/common';
import {BorrowedBookResponse} from '../../../../services/models/borrowed-book-response';
import {PageResponseBorrowedBookResponse} from '../../../../services/models/page-response-borrowed-book-response';
import {BookService} from '../../../../services/services/book.service';
import {RouterLink} from '@angular/router';

@Component({
  selector: 'app-returned-book-list',
  standalone: true,
  imports: [
    NgForOf,
    NgIf
  ],
  templateUrl: './returned-book-list.component.html',
  styleUrls: ['./returned-book-list.component.scss']
})
export class ReturnedBookListComponent implements OnInit {
  returnedBooks: PageResponseBorrowedBookResponse = { totalPages: 0 };
  page = 0;
  size = 5;
  message = '';
  level = 'success';

  constructor(
    private bookService: BookService
  ) {
  }

  ngOnInit(): void {
    this.findAllReturnedBooks();
  }

  private findAllReturnedBooks() {
    this.bookService.findAllReturnedBooks({
      page: this.page,
      size: this.size
    }).subscribe({
      next: (resp) => {
        this.returnedBooks = resp;
      }
    })
  }

  approveBookReturn(book: BorrowedBookResponse) {
    if(!book.returned) {
      return;
    }
    this.bookService.approvedReturnBorrowBook({
      'book-id': book.id as number
    }).subscribe({
      next: () => {
        this.level = 'success';
        this.message = 'Book return approved';
        this.findAllReturnedBooks();
      }
    });
  }

  goToFirstPage() {
    if (this.page > 0) {
      this.page = 0;
      this.findAllReturnedBooks();
    }
  }

  goToPreviousPage() {
    if (this.page > 0) {
      this.page--;
      this.findAllReturnedBooks();
    }
  }

  goToPage(pageIndex: number) {
    if (pageIndex >= 0 && pageIndex < this.page) {
      this.page = pageIndex;
      this.findAllReturnedBooks();
    }
  }

  goToNextPage() {
    if (!this.isLastPage) {
      this.page++;
      this.findAllReturnedBooks();
    }
  }

  goToLastPage() {
    if (!this.isLastPage) {
      this.page = (this.returnedBooks.totalPages as number) - 1;
      this.findAllReturnedBooks();
    }
  }

  get isLastPage(): boolean {
    return this.page == this.returnedBooks.totalPages as number - 1;
  }
}
