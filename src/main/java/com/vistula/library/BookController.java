package com.vistula.library;

import java.time.Year;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// REST API for books. All answers are JSON.
@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookRepository repository;

    public BookController(BookRepository repository) {
        this.repository = repository;
    }

    // GET /api/books                    -> all books
    // GET /api/books?search=java        -> search in title or author
    // GET /api/books?available=true     -> only available (or false = only borrowed) books
    @GetMapping
    public List<Book> getAll(@RequestParam(required = false) String search,
                             @RequestParam(required = false) Boolean available) {
        List<Book> books = (search == null || search.isBlank())
                ? repository.findAll()
                : repository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(search, search);
        return books.stream()
                .filter(b -> available == null || b.isAvailable() == available)
                .sorted(Comparator.comparing(Book::getId))
                .toList();
    }

    // GET /api/books/{id} -> 200 or 404
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        return repository.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(notFound(id));
    }

    // POST /api/books -> 201 Created or 400 Bad Request
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Book book) {
        String error = validate(book);
        if (error != null) {
            return badRequest(error);
        }
        book.setId(null);          // the database creates the ID
        book.setBorrowedBy(null);  // a new book is always available
        Book saved = repository.save(book);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // PUT /api/books/{id} -> update title, author and year (200, 400 or 404)
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Book data) {
        String error = validate(data);
        if (error != null) {
            return badRequest(error);
        }
        return repository.findById(id)
                .<ResponseEntity<?>>map(book -> {
                    book.setTitle(data.getTitle().trim());
                    book.setAuthor(data.getAuthor().trim());
                    book.setPublishedYear(data.getPublishedYear());
                    return ResponseEntity.ok(repository.save(book));
                })
                .orElse(notFound(id));
    }

    // DELETE /api/books/{id} -> 204 No Content or 404
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            return notFound(id);
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // POST /api/books/{id}/borrow  body: {"borrower": "Anna"}
    // -> 200, 400 (no name), 404 (no book) or 409 (already borrowed)
    @PostMapping("/{id}/borrow")
    public ResponseEntity<?> borrow(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String borrower = body == null ? null : body.get("borrower");
        if (borrower == null || borrower.isBlank()) {
            return badRequest("borrower is required");
        }
        return repository.findById(id)
                .<ResponseEntity<?>>map(book -> {
                    if (!book.isAvailable()) {
                        return conflict("Book is already borrowed by " + book.getBorrowedBy());
                    }
                    book.setBorrowedBy(borrower.trim());
                    return ResponseEntity.ok(repository.save(book));
                })
                .orElse(notFound(id));
    }

    // POST /api/books/{id}/return -> 200, 404 or 409 (book is not borrowed)
    @PostMapping("/{id}/return")
    public ResponseEntity<?> giveBack(@PathVariable Long id) {
        return repository.findById(id)
                .<ResponseEntity<?>>map(book -> {
                    if (book.isAvailable()) {
                        return conflict("Book is not borrowed");
                    }
                    book.setBorrowedBy(null);
                    return ResponseEntity.ok(repository.save(book));
                })
                .orElse(notFound(id));
    }

    // ---------- Helpers ----------

    // Returns an error message, or null when the data is OK
    private String validate(Book b) {
        if (b == null) return "Request body is missing";
        if (b.getTitle() == null || b.getTitle().isBlank()) return "title is required";
        if (b.getAuthor() == null || b.getAuthor().isBlank()) return "author is required";
        Integer year = b.getPublishedYear();
        if (year != null && (year < 0 || year > Year.now().getValue() + 1)) return "publishedYear is not valid";
        return null;
    }

    private ResponseEntity<?> notFound(Long id) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Book with id " + id + " not found"));
    }

    private ResponseEntity<?> badRequest(String message) {
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    private ResponseEntity<?> conflict(String message) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", message));
    }
}
