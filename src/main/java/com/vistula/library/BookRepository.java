package com.vistula.library;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring creates the SQL for these methods automatically
public interface BookRepository extends JpaRepository<Book, Long> {

    // Search in title OR author (ignoring upper/lower case)
    List<Book> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(String title, String author);
}
