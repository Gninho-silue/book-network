import {Component, OnInit} from '@angular/core';
import {NgForOf, NgIf} from '@angular/common';
import {BorrowedBookResponse} from '../../../../services/models/borrowed-book-response';
import {PageResponseBorrowedBookResponse} from '../../../../services/models/page-response-borrowed-book-response';
import {BookService} from '../../../../services/services/book.service';
import {FeedbackRequest} from '../../../../services/models/feedback-request';
import {FormsModule} from '@angular/forms';
import {RatingComponent} from '../../components/rating/rating.component';
import {RouterLink} from '@angular/router';
import {FeedbackService} from '../../../../services/services/feedback.service';

@Component({
  selector: 'app-borrowed-book-list',
  imports: [
    NgForOf,
    NgIf,
    FormsModule,
    RatingComponent,
    RouterLink
  ],
  templateUrl: './borrowed-book-list.component.html',
  styleUrls: ['./borrowed-book-list.component.scss']
})
export class BorrowedBookListComponent implements OnInit {
  borrowedBooks: PageResponseBorrowedBookResponse = { totalPages: 0 };
  feedbackRequest: FeedbackRequest = {bookId: 0, comment: '', note: 0}
   page = 0;
  size = 5;
  selectedBook: BorrowedBookResponse | undefined = undefined;
  successMsg = '';

  constructor(
    private bookService: BookService,
    private feedbackService: FeedbackService
  ) {
  }

  ngOnInit(): void {
       this.findAllBorrowedBooks()
  }

  returnedBorrowedBook(book: BorrowedBookResponse) {
    this.selectedBook = book;
    this.feedbackRequest.bookId = book.id as number;

  }

  private findAllBorrowedBooks() {
    this.bookService.findAllBorrowedBooks(
      {
        page: this.page,
        size: this.size
      }).subscribe({
      next: (resp) => {
        this.borrowedBooks = resp;
      }
    })
  }


  goToFirstPage() {
    if (this.page > 0) {
      this.page = 0;
      this.findAllBorrowedBooks();
    }
  }

  goToPreviousPage() {
    if (this.page > 0) {
      this.page--;
      this.findAllBorrowedBooks();
    }
  }

  goToPage(pageIndex: number) {
    if (pageIndex >= 0 && pageIndex < this.page) {
      this.page = pageIndex;
      this.findAllBorrowedBooks();
    }
  }

  goToNextPage() {
    if (!this.isLastPage) {
      this.page++;
      this.findAllBorrowedBooks();
    }
  }

  goToLastPage() {
    if (!this.isLastPage) {
      this.page = (this.borrowedBooks.totalPages as number) - 1;
      this.findAllBorrowedBooks();
    }
  }

  get isLastPage(): boolean {
    return this.page == this.borrowedBooks.totalPages as number - 1;
  }


  returnBook(withFeedback: boolean) {
    this.bookService.returnBorrowBook({
      'book-id': this.selectedBook?.id as number,
    }).subscribe({
      next: () => {
        if (withFeedback) {
          this.giveFeedback();
          this.successMsg = 'Thank you for your feedback ! Book successfully returned.';
        }
        else {
          this.successMsg = 'Book successfully returned.';
        }
        this.selectedBook = undefined;
        this.findAllBorrowedBooks();
      },
      error: (err) => {
        console.log(err);
        this.successMsg = err.message;
      }
    });
  }

  private giveFeedback() {
    this.feedbackService.saveFeedback({
      body: this.feedbackRequest
    }).subscribe({
      next: () => {}
    });
  }
}
