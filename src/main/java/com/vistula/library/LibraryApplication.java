package com.vistula.library;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class LibraryApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryApplication.class, args);
    }

    // Adds sample books only the first time (when the database is empty)
    @Bean
    public CommandLineRunner loadData(BookRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.save(new Book("Clean Code", "Robert C. Martin", 2008));
                repository.save(new Book("The Pragmatic Programmer", "Andrew Hunt, David Thomas", 1999));
                repository.save(new Book("Head First Java", "Kathy Sierra, Bert Bates", 2003));
                repository.save(new Book("Effective Java", "Joshua Bloch", 2018));
                repository.save(new Book("Spring in Action", "Craig Walls", 2022));
            }
        };
    }
}
