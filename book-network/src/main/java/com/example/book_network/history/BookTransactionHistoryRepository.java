package com.example.book_network.history;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;


import java.util.Collection;
import java.util.Optional;
import java.util.Set;

public interface BookTransactionHistoryRepository extends JpaRepository<BookTransactionHistory, Integer> {

    @Query(
        """
            SELECT history
            FROM BookTransactionHistory history
            WHERE history.user.id = :userId
        """
    )
    @EntityGraph(attributePaths = "book")
    Page<BookTransactionHistory> findAllBorrowedBook(Pageable pageable, Integer userId);

    @Query(
        """
            SELECT history
            FROM BookTransactionHistory history
            WHERE history.book.owner.id = :userId
        """
    )
    @EntityGraph(attributePaths = "book")
    Page<BookTransactionHistory> findAllReturnedBook(Pageable pageable, Integer userId);

    /** True while someone has the book, or has returned it without the owner's approval yet. */
    boolean existsByBookIdAndReturnedApprovedFalse(Integer bookId);

    boolean existsByBookIdAndUserId(Integer bookId, Integer userId);

    @Query(
        """
            SELECT history.book.id
            FROM BookTransactionHistory history
            WHERE history.book.id IN :bookIds
            AND history.returnedApproved = false
        """
    )
    Set<Integer> findBookIdsOnLoan(Collection<Integer> bookIds);

    @Query(
          """
            SELECT transaction
            FROM BookTransactionHistory transaction
            WHERE transaction.user.id = :userId AND transaction.book.id = :bookId
            AND transaction.returned = false
            AND transaction.returnedApproved = false
          """
    )
    Optional<BookTransactionHistory> findByBookIdAndUserId(Integer bookId, Integer userId);

    @Query(
            """
              SELECT transaction
              FROM BookTransactionHistory transaction
              WHERE transaction.book.owner.id = :userId AND transaction.book.id = :bookId
              AND transaction.returned = true
              AND transaction.returnedApproved = false
            """
    )
    Optional<BookTransactionHistory> findByBookIdAndOwnerId(Integer bookId, Integer userId);
}
