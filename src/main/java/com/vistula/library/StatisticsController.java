package com.vistula.library;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// GET /api/books/statistics -> how many books are available and borrowed
@RestController
public class StatisticsController {

    private final BookRepository repository;

    public StatisticsController(BookRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/books/statistics")
    public Map<String, Object> statistics() {
        List<Book> books = repository.findAll();
        long borrowed = books.stream().filter(b -> !b.isAvailable()).count();
        return Map.of(
                "totalBooks", books.size(),
                "availableBooks", books.size() - borrowed,
                "borrowedBooks", borrowed
        );
    }
}
