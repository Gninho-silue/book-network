package com.example.book_network.feedback;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Integer> {
    @Query(
        """
            SELECT feedback
            FROM Feedback feedback
            WHERE feedback.book.id=:bookId
        """
    )
    Page<Feedback> findAllByBookId(Integer bookId, Pageable pageable);

    /** Ratings of all the given books in one query. Books without a review are absent. */
    @Query(
        """
            SELECT new com.example.book_network.feedback.BookRating(feedback.book.id, AVG(feedback.note))
            FROM Feedback feedback
            WHERE feedback.book.id IN :bookIds
            GROUP BY feedback.book.id
        """
    )
    List<BookRating> findRatings(Collection<Integer> bookIds);

}
