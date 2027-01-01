import { Component, OnInit } from '@angular/core';
import { BookService } from '../../../../services/services/book.service';
import { Router } from '@angular/router';
import { PageResponseBookResponse } from '../../../../services/models/page-response-book-response';
import { NgForOf, NgIf } from '@angular/common';
import { BookCardComponent } from '../../components/book-card/book-card.component';
import { BookResponse } from '../../../../services/models/book-response';

@Component({
  selector: 'app-book-list',
  imports: [
    NgForOf,
    BookCardComponent,
    NgIf
  ],
  templateUrl: './book-list.component.html',
  styleUrl: './book-list.component.scss'
})
export class BookListComponent implements OnInit {
  bookResponse: PageResponseBookResponse = { totalPages: 0 };
  protected page = 0;
  private size = 5;
  message = '';
  level = '';

  constructor(
    private bookService: BookService,
    private router: Router,
  ) {
  }

  ngOnInit() {
    this.findAllBooks();
  }

  private findAllBooks() {
    this.bookService.findAllBooks({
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

  borrowBook(book: BookResponse) {
    this.message = '';
    this.bookService.borrowBook({
      'book-id': book.id as number
    }).subscribe({
      next: () => {
        this.level = 'success';
        this.message = 'Book was successfully borrowed';
        this.scrollToMessage();
        this.showToast();
      },
      error: (err) => {
        this.level = 'error';
        this.message = err.error.error;
        this.scrollToMessage();
        this.showToast();
      }
    });
  }

  displayDetails(book: BookResponse) {
    this.router.navigate(['books', 'details', book.id]);
  }

  scrollToMessage() {
    setTimeout(() => {
      const messageElement = document.getElementById('messageBox');
      if (messageElement) {
        messageElement.scrollIntoView({ behavior: 'smooth', block: 'center' });
      } else {
      }
    }, 500);
  }

  showToast() {
    setTimeout(() => this.message = '', 5000);
  }


}
