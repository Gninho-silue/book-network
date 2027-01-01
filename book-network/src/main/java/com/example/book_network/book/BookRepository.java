package com.example.book_network.book;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface BookRepository extends JpaRepository<Book, Integer>, JpaSpecificationExecutor<Book> {


    /** Books other readers share, filtered on a lowercase part of the title, author or ISBN. */
    @Query("""
            SELECT book
            FROM Book book
            WHERE book.archived = false
            AND book.shareable = true
            AND book.owner.id != :userId
            AND (locate(:query, lower(book.title)) > 0
                OR locate(:query, lower(book.authorName)) > 0
                OR locate(:query, lower(book.isbn)) > 0)
           """
    )
    @EntityGraph(attributePaths = "owner")
    Page<Book> findAllDisplayableBooks(Pageable pageable, Integer userId, String query);

    /** Loads the owners in the same query rather than one by one. */
    @Override
    @EntityGraph(attributePaths = "owner")
    Page<Book> findAll(Specification<Book> specification, Pageable pageable);
}
