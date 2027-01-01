package com.example.book_network.feedback;

import com.example.book_network.book.Book;
import com.example.book_network.book.BookService;
import com.example.book_network.common.PageResponse;
import com.example.book_network.exception.OperationNotPermittedException;
import com.example.book_network.history.BookTransactionHistoryRepository;
import com.example.book_network.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class FeedbackService {


    private final BookService bookService;
    private final FeedbackMapper feedbackMapper;
    private final FeedbackRepository feedbackRepository;
    private final BookTransactionHistoryRepository transactionHistoryRepository;

    public Integer save(FeedbackRequest request, Authentication connectedUser) {
        User user = (User) connectedUser.getPrincipal();
        Book book = bookService.findVisibleBook(request.bookId(), user);
        if (Objects.equals(book.getOwner().getId(), user.getId())) {
            throw new OperationNotPermittedException("You cannot give a feedback for your own Book.");
        }
        // A past or current loan is enough, even if the owner has withdrawn the book since
        if (!transactionHistoryRepository.existsByBookIdAndUserId(book.getId(), user.getId())) {
            throw new OperationNotPermittedException("You can only review a book you have borrowed.");
        }
        Feedback feedback = feedbackMapper.toFeedback(request);
        return feedbackRepository.save(feedback).getId();
    }

    public PageResponse<FeedbackResponse> findAllFeedbackByBook(Integer bookId, int page, int size, Authentication connectedUser) {
        Pageable pageable = PageRequest.of(page, size);
        User user = (User) connectedUser.getPrincipal();
        bookService.findVisibleBook(bookId, user);
        Page<Feedback> feedbacks = feedbackRepository.findAllByBookId(bookId, pageable);
        List<FeedbackResponse> feedbackResponses = feedbacks.stream()
                .map(f ->feedbackMapper.toFeedbackResponse(f, user.getId()))
                .toList();

        return new PageResponse<>(
                feedbackResponses,
                feedbacks.getNumber(),
                feedbacks.getSize(),
                feedbacks.getTotalElements(),
                feedbacks.getTotalPages(),
                feedbacks.isFirst(),
                feedbacks.isLast()
        );

    }
}
