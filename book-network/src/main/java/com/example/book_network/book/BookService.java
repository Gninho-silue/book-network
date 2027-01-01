package com.example.book_network.book;

import com.example.book_network.common.PageResponse;
import com.example.book_network.exception.OperationNotPermittedException;
import com.example.book_network.feedback.BookRating;
import com.example.book_network.feedback.FeedbackRepository;
import com.example.book_network.file.FileStorageService;
import com.example.book_network.history.BookTransactionHistory;
import com.example.book_network.history.BookTransactionHistoryRepository;
import com.example.book_network.user.User;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookService {

    private static final String ALREADY_BORROWED = "The requested book is already borrowed.";
    private static final double NO_RATE = 0.0;

    private final BookMapper bookMapper;
    private final BookTransactionHistoryRepository transactionHistoryRepository;
    private final BookRepository bookRepository;
    private final FeedbackRepository feedbackRepository;
    private final FileStorageService fileStorageService;

    public Integer save(BookRequest request, Authentication connectedUser) {
        User user = (User) connectedUser.getPrincipal();
        if (request.id() != null) {
            return update(request, user);
        }
        Book book = bookMapper.toBook(request);
        book.setOwner(user);

        return bookRepository.save(book).getId();
    }

    private Integer update(BookRequest request, User user) {
        Book book = bookRepository.findById(request.id())
                .orElseThrow(() -> new EntityNotFoundException("No book found with the ID: " + request.id()));
        if (!Objects.equals(book.getOwner().getId(), user.getId())) {
            throw new OperationNotPermittedException("You can only edit books that belong to you.");
        }
        book.setTitle(request.title());
        book.setAuthorName(request.authorName());
        book.setIsbn(request.isbn());
        book.setSynopsis(request.synopsis());
        book.setShareable(request.shareable());
        return bookRepository.save(book).getId();
    }

    public BookResponse findById(Integer bookId, Authentication connectedUser) {
        Book book = findVisibleBook(bookId, (User) connectedUser.getPrincipal());
        boolean available = !transactionHistoryRepository.existsByBookIdAndReturnedApprovedFalse(bookId);
        return bookMapper.toBookResponse(book, available, findRates(List.of(bookId)).getOrDefault(bookId, NO_RATE));
    }

    /**
     * Finds a book the user may open: shared, their own, or one they have borrowed.
     * Any other book is reported as missing, so that its existence is not revealed.
     */
    public Book findVisibleBook(Integer bookId, User user) {
        return bookRepository.findById(bookId)
                .filter(book -> book.isShareable() && !book.isArchived()
                        || Objects.equals(book.getOwner().getId(), user.getId())
                        || transactionHistoryRepository.existsByBookIdAndUserId(bookId, user.getId()))
                .orElseThrow(() -> new EntityNotFoundException("No book found with the ID: " + bookId));
    }

    public PageResponse<BookResponse> findAllBooks(String query, int page, int size, Authentication connectedUser) {
        User user = ((User) connectedUser.getPrincipal());
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdDate").descending());
        return toPageResponse(bookRepository.findAllDisplayableBooks(
                pageable, user.getId(), query.strip().toLowerCase(Locale.ROOT)));
    }

    public PageResponse<BookResponse> findAllBooksOwner(int page, int size, Authentication connectedUser) {
        User user = (User) connectedUser.getPrincipal();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdDate").descending());
        return toPageResponse(bookRepository.findAll(BookSpecification.withOwnerId(user.getId()), pageable));
    }

    private PageResponse<BookResponse> toPageResponse(Page<Book> books) {
        // One query each for the whole page rather than one per book
        List<Integer> bookIds = books.map(Book::getId).getContent();
        Set<Integer> onLoan = transactionHistoryRepository.findBookIdsOnLoan(bookIds);
        Map<Integer, Double> rates = findRates(bookIds);
        return new PageResponse<>(
                books.stream().map(book -> bookMapper.toBookResponse(
                        book, !onLoan.contains(book.getId()), rates.getOrDefault(book.getId(), NO_RATE))).toList(),
                books.getNumber(),
                books.getSize(),
                books.getTotalElements(),
                books.getTotalPages(),
                books.isFirst(),
                books.isLast());
    }

    private Map<Integer, Double> findRates(Collection<Integer> bookIds) {
        return feedbackRepository.findRatings(bookIds).stream()
                .collect(Collectors.toMap(BookRating::bookId, BookRating::rounded));
    }

    public PageResponse<BorrowedBookResponse> findAllBorrowedBooks(int page, int size, Authentication connectedUser) {
        User user = (User) connectedUser.getPrincipal();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdDate").descending());
        return toLoanPageResponse(transactionHistoryRepository.findAllBorrowedBook(pageable, user.getId()));
    }

    public PageResponse<BorrowedBookResponse> findAllReturnedBooks(int page, int size, Authentication connectedUser) {
        User user = (User) connectedUser.getPrincipal();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdDate").descending());
        return toLoanPageResponse(transactionHistoryRepository.findAllReturnedBook(pageable, user.getId()));
    }

    private PageResponse<BorrowedBookResponse> toLoanPageResponse(Page<BookTransactionHistory> loans) {
        Map<Integer, Double> rates = findRates(loans.stream().map(loan -> loan.getBook().getId()).collect(Collectors.toSet()));
        return new PageResponse<>(
                loans.stream().map(loan -> bookMapper.toBorrowedBookResponse(
                        loan, rates.getOrDefault(loan.getBook().getId(), NO_RATE))).toList(),
                loans.getNumber(),
                loans.getSize(),
                loans.getTotalElements(),
                loans.getTotalPages(),
                loans.isFirst(),
                loans.isLast());
    }

    public Integer updateShareableStatus(Integer bookId, Authentication connectedUser) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("No book found with the ID: " + bookId));

        User user = (User) connectedUser.getPrincipal();
        if (!Objects.equals(book.getOwner().getId(), user.getId())) {
            throw new OperationNotPermittedException(
                    "You can only update the shareable status of books that belong to you.");
        }
        book.setShareable(!book.isShareable());
        bookRepository.save(book);
        return bookId;
    }

    public Integer updateArchivedStatus(Integer bookId, Authentication connectedUser) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("No book found with the ID: " + bookId));
        User user = (User) connectedUser.getPrincipal();
        if (!Objects.equals(book.getOwner().getId(), user.getId())) {
            throw new OperationNotPermittedException(
                    "You can only update the archived status of books that belong to you.");
        }
        book.setArchived(!book.isArchived());
        bookRepository.save(book);
        return bookId;
    }

    public Integer borrowBook(Integer bookId, Authentication connectedUser) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("No book found with the ID: " + bookId));

        if (book.isArchived() || !book.isShareable()) {
            throw new OperationNotPermittedException("The requested book is archived or not shareable.");
        }

        User user = (User) connectedUser.getPrincipal();
        if (Objects.equals(book.getOwner().getId(), user.getId())) {
            throw new OperationNotPermittedException("You cannot borrow your own Book.");
        }

        if (transactionHistoryRepository.existsByBookIdAndReturnedApprovedFalse(bookId)) {
            throw new OperationNotPermittedException(ALREADY_BORROWED);
        }

        BookTransactionHistory bookTransactionHistory = BookTransactionHistory.builder()
                .user(user)
                .book(book)
                .returned(false)
                .returnedApproved(false)
                .build();

        try {
            return transactionHistoryRepository.save(bookTransactionHistory).getId();
        } catch (DataIntegrityViolationException e) {
            // Another request borrowed it between the check and the insert: the unique index refused this one
            throw new OperationNotPermittedException(ALREADY_BORROWED);
        }
    }

    public Integer returnBorrowBook(Integer bookId, Authentication connectedUser) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("No book found with the ID: " + bookId));
        User user = (User) connectedUser.getPrincipal();
        if (Objects.equals(book.getOwner().getId(), user.getId())) {
            throw new OperationNotPermittedException("You cannot borrow or returned your own Book.");
        }

        BookTransactionHistory bookTransactionHistory = transactionHistoryRepository
                .findByBookIdAndUserId(bookId, user.getId())
                .orElseThrow(() -> new OperationNotPermittedException("You did not borrow this Book."));

        bookTransactionHistory.setReturned(true);
        return transactionHistoryRepository.save(bookTransactionHistory).getId();
    }

    public Integer approvedReturnBorrowBook(Integer bookId, Authentication connectedUser) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("No book found with the ID: " + bookId));
        User user = (User) connectedUser.getPrincipal();
        if (!Objects.equals(book.getOwner().getId(), user.getId())) {
            throw new OperationNotPermittedException("You cannot approve the return of a book you do not own.");
        }

        BookTransactionHistory bookTransactionHistory = transactionHistoryRepository
                .findByBookIdAndOwnerId(bookId, user.getId())
                .orElseThrow(() -> new OperationNotPermittedException("The Book is not returned yet. " +
                        "You cannot approved its return."));
        bookTransactionHistory.setReturnedApproved(true);

        return transactionHistoryRepository.save(bookTransactionHistory).getId();
    }

    public void uploadBookCoverPicture(MultipartFile file, Authentication connectedUser, Integer bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("No book found with the ID: " + bookId));

        User user = (User) connectedUser.getPrincipal();
        if (!Objects.equals(book.getOwner().getId(), user.getId())) {
            throw new OperationNotPermittedException("You can only change the cover of books that belong to you.");
        }
        var bookCover = fileStorageService.saveFile(file, user.getId());
        book.setBookCover(bookCover);
        bookRepository.save(book);
    }
}
