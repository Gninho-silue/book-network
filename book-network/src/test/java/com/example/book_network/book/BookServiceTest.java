package com.example.book_network.book;

import com.example.book_network.exception.OperationNotPermittedException;
import com.example.book_network.feedback.FeedbackRepository;
import com.example.book_network.file.FileStorageService;
import com.example.book_network.history.BookTransactionHistory;
import com.example.book_network.history.BookTransactionHistoryRepository;
import com.example.book_network.user.User;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Optional;

import static com.example.book_network.TestUsers.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    private static final int BOOK_ID = 1;

    @Spy // plain mapping code: using the real one keeps the assertions meaningful
    private BookMapper bookMapper = new BookMapper();
    @Mock
    private BookTransactionHistoryRepository historyRepository;
    @Mock
    private BookRepository bookRepository;
    @Mock
    private FeedbackRepository feedbackRepository;
    @Mock
    private FileStorageService fileStorageService;
    @InjectMocks
    private BookService service;

    private final User owner = user(1, "Olga");
    private final User reader = user(2, "Rami");
    private Book book;

    @BeforeEach
    void setUp() {
        book = Book.builder().id(BOOK_ID).title("Dune").authorName("Frank Herbert").isbn("978-0441013593")
                .synopsis("Sand.").shareable(true).archived(false).owner(owner).bookCover("covers/dune.png").build();
    }

    @Nested
    class Save {

        @Test
        void storesANewBookForTheConnectedUser() {
            when(bookRepository.save(any())).thenReturn(book);

            Integer id = service.save(new BookRequest(null, "Dune", "Frank Herbert", "978-0441013593", "Sand.", true), as(owner));

            Book saved = savedBook();
            assertThat(id).isEqualTo(BOOK_ID);
            assertThat(saved.getOwner()).isEqualTo(owner);
            assertThat(saved.getTitle()).isEqualTo("Dune");
            assertThat(saved.getIsbn()).isEqualTo("978-0441013593");
            assertThat(saved.isShareable()).isTrue();
        }

        @Test
        void editingKeepsTheCoverAndTheArchivedStatus() {
            bookExists();
            book.setArchived(true);
            when(bookRepository.save(any())).thenReturn(book);

            service.save(new BookRequest(BOOK_ID, "Dune Messiah", "Frank Herbert", "978", "More sand.", false), as(owner));

            Book saved = savedBook();
            assertThat(saved.getTitle()).isEqualTo("Dune Messiah");
            assertThat(saved.getBookCover()).isEqualTo("covers/dune.png");
            assertThat(saved.isArchived()).isTrue();
        }

        @Test
        void editingSomeoneElsesBookIsRejected() {
            bookExists();
            var request = new BookRequest(BOOK_ID, "Stolen", "X", "1", "x", true);

            assertThatThrownBy(() -> service.save(request, as(reader)))
                    .isInstanceOf(OperationNotPermittedException.class);
            verify(bookRepository, never()).save(any());
        }
    }

    @Nested
    class Find {

        @Test
        void returnsTheBook() {
            bookExists();

            BookResponse response = service.findById(BOOK_ID, as(reader));

            assertThat(response.getTitle()).isEqualTo("Dune");
            assertThat(response.getOwner()).isEqualTo("Olga Reader");
        }

        @Test
        void unknownBookIsNotFound() {
            when(bookRepository.findById(BOOK_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.findById(BOOK_ID, as(reader))).isInstanceOf(EntityNotFoundException.class);
        }

        @Test
        void listsBooksNewestFirstWithPagingInformation() {
            Pageable pageable = PageRequest.of(1, 2, Sort.by("createdDate").descending());
            when(bookRepository.findAllDisplayableBooks(pageable, reader.getId(), "dune"))
                    .thenReturn(new PageImpl<>(List.of(book), pageable, 3));

            var page = service.findAllBooks(" DUNE ", 1, 2, as(reader));

            assertThat(page.getContent()).extracting(BookResponse::getTitle).containsExactly("Dune");
            assertThat(page.getTotalElements()).isEqualTo(3);
            assertThat(page.getTotalPages()).isEqualTo(2);
            assertThat(page.isLast()).isTrue();
        }
    }

    @Nested
    class Status {

        @Test
        void ownerTogglesShareable() {
            bookExists();
            service.updateShareableStatus(BOOK_ID, as(owner));
            assertThat(savedBook().isShareable()).isFalse();
        }

        @Test
        void ownerTogglesArchived() {
            bookExists();
            service.updateArchivedStatus(BOOK_ID, as(owner));
            assertThat(savedBook().isArchived()).isTrue();
        }

        @Test
        void anotherUserCannotChangeThem() {
            bookExists();

            assertThatThrownBy(() -> service.updateShareableStatus(BOOK_ID, as(reader)))
                    .isInstanceOf(OperationNotPermittedException.class);
            assertThatThrownBy(() -> service.updateArchivedStatus(BOOK_ID, as(reader)))
                    .isInstanceOf(OperationNotPermittedException.class);
            verify(bookRepository, never()).save(any());
        }
    }

    @Nested
    class Borrow {

        @Test
        void recordsTheLoan() {
            bookExists();
            historySaves();

            service.borrowBook(BOOK_ID, as(reader));

            BookTransactionHistory loan = savedLoan();
            assertThat(loan.getUser()).isEqualTo(reader);
            assertThat(loan.getBook()).isEqualTo(book);
            assertThat(loan.isReturned()).isFalse();
            assertThat(loan.isReturnedApproved()).isFalse();
        }

        @Test
        void ownBookIsRejected() {
            bookExists();
            assertBorrowRejected(owner, "You cannot borrow your own Book.");
        }

        @Test
        void archivedBookIsRejected() {
            bookExists();
            book.setArchived(true);
            assertBorrowRejected(reader, "The requested book is archived or not shareable.");
        }

        @Test
        void nonShareableBookIsRejected() {
            bookExists();
            book.setShareable(false);
            assertBorrowRejected(reader, "The requested book is archived or not shareable.");
        }

        @Test
        void bookOnLoanIsRejected() {
            bookExists();
            when(historyRepository.existsByBookIdAndReturnedApprovedFalse(BOOK_ID)).thenReturn(true);
            assertBorrowRejected(reader, "The requested book is already borrowed.");
        }

        @Test
        void losingARaceForTheBookIsRejected() {
            bookExists();
            when(historyRepository.save(any())).thenThrow(new DataIntegrityViolationException("one_open_loan_per_book"));

            assertThatThrownBy(() -> service.borrowBook(BOOK_ID, as(reader)))
                    .isInstanceOf(OperationNotPermittedException.class)
                    .hasMessage("The requested book is already borrowed.");
        }

        private void assertBorrowRejected(User user, String reason) {
            assertThatThrownBy(() -> service.borrowBook(BOOK_ID, as(user)))
                    .isInstanceOf(OperationNotPermittedException.class).hasMessage(reason);
            verify(historyRepository, never()).save(any());
        }
    }

    @Nested
    class Return {

        @Test
        void borrowerReturnsTheBook() {
            bookExists();
            historySaves();
            when(historyRepository.findByBookIdAndUserId(BOOK_ID, reader.getId()))
                    .thenReturn(Optional.of(new BookTransactionHistory()));

            service.returnBorrowBook(BOOK_ID, as(reader));

            assertThat(savedLoan().isReturned()).isTrue();
            assertThat(savedLoan().isReturnedApproved()).isFalse();
        }

        @Test
        void bookThatWasNotBorrowedIsRejected() {
            bookExists();
            when(historyRepository.findByBookIdAndUserId(BOOK_ID, reader.getId())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.returnBorrowBook(BOOK_ID, as(reader)))
                    .isInstanceOf(OperationNotPermittedException.class).hasMessage("You did not borrow this Book.");
        }

        @Test
        void ownerApprovesTheReturn() {
            bookExists();
            historySaves();
            when(historyRepository.findByBookIdAndOwnerId(BOOK_ID, owner.getId()))
                    .thenReturn(Optional.of(BookTransactionHistory.builder().returned(true).build()));

            service.approvedReturnBorrowBook(BOOK_ID, as(owner));

            assertThat(savedLoan().isReturnedApproved()).isTrue();
        }

        @Test
        void onlyTheOwnerCanApprove() {
            bookExists();
            assertThatThrownBy(() -> service.approvedReturnBorrowBook(BOOK_ID, as(reader)))
                    .isInstanceOf(OperationNotPermittedException.class);
            verifyNoInteractions(historyRepository);
        }
    }

    @Nested
    class Cover {

        private final MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[]{1});

        @Test
        void ownerReplacesTheCover() {
            bookExists();
            when(fileStorageService.saveFile(file, owner.getId())).thenReturn("covers/new.png");

            service.uploadBookCoverPicture(file, as(owner), BOOK_ID);

            assertThat(savedBook().getBookCover()).isEqualTo("covers/new.png");
        }

        @Test
        void anotherUserCannotReplaceIt() {
            bookExists();
            assertThatThrownBy(() -> service.uploadBookCoverPicture(file, as(reader), BOOK_ID))
                    .isInstanceOf(OperationNotPermittedException.class);
            verifyNoInteractions(fileStorageService);
        }
    }

    private void bookExists() {
        when(bookRepository.findById(BOOK_ID)).thenReturn(Optional.of(book));
    }

    private void historySaves() {
        when(historyRepository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    private Book savedBook() {
        ArgumentCaptor<Book> captor = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository).save(captor.capture());
        return captor.getValue();
    }

    private BookTransactionHistory savedLoan() {
        ArgumentCaptor<BookTransactionHistory> captor = ArgumentCaptor.forClass(BookTransactionHistory.class);
        verify(historyRepository).save(captor.capture());
        return captor.getValue();
    }

    private static Authentication as(User user) {
        return new TestingAuthenticationToken(user, null);
    }
}
