package com.example.Library_Management.controller;

import com.example.Library_Management.dto.BorrowingDTO;
import com.example.Library_Management.entity.Borrowing;
import com.example.Library_Management.entity.User;
import com.example.Library_Management.entity.Book;
import com.example.Library_Management.service.BorrowingService;
import com.example.Library_Management.service.UserService;
import com.example.Library_Management.service.BookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/borrowings")
@CrossOrigin(origins = { "http://localhost:3000", "http://localhost:5173" })
public class BorrowingController {

    @Autowired
    private BorrowingService borrowingService;

    @Autowired
    private UserService userService;

    @Autowired
    private BookService bookService;

    // SAFE Helper method: Convert Borrowing -> BorrowingDTO (handles missing entities)
    private BorrowingDTO toDTOSafe(Borrowing b) {
        try {
            // Check if book and user exist before accessing them
            if (b.getBook() == null || b.getUser() == null) {
                System.out.println("Warning: Borrowing " + b.getId() + " has null book or user");
                return createFallbackDTO(b);
            }
            
            // Try to access the properties - this will trigger the lazy loading
            // and throw exception if entities don't exist
            Long bookId = b.getBook().getId();
            Long userId = b.getUser().getId();
            String bookTitle = b.getBook().getTitle();
            String username = b.getUser().getUsername();
            
            return new BorrowingDTO(
                    b.getId(),
                    userId,
                    username,
                    bookId,
                    bookTitle,
                    b.getStatus().name(),
                    b.getBorrowDate(),
                    b.getDueDate(),
                    b.getReturnDate());
                    
        } catch (Exception e) {
            System.err.println("Error converting borrowing " + b.getId() + " to DTO: " + e.getMessage());
            return createFallbackDTO(b);
        }
    }

    // Create fallback DTO when entities are missing
    private BorrowingDTO createFallbackDTO(Borrowing b) {
        return new BorrowingDTO(
                b.getId(),
                b.getUser() != null ? b.getUser().getId() : -1L,
                b.getUser() != null ? b.getUser().getUsername() : "Unknown User",
                b.getBook() != null ? b.getBook().getId() : -1L,
                b.getBook() != null ? b.getBook().getTitle() : "Deleted Book",
                b.getStatus().name(),
                b.getBorrowDate(),
                b.getDueDate(),
                b.getReturnDate());
    }

    // GET all borrowings - FIXED VERSION
    @GetMapping
    public ResponseEntity<List<BorrowingDTO>> getAllBorrowings() {
        try {
            List<Borrowing> borrowings = borrowingService.getAllBorrowings();
            List<BorrowingDTO> dtoList = borrowings.stream()
                    .map(this::toDTOSafe) // Use safe method instead of toDTO
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtoList);
        } catch (Exception e) {
            System.err.println("Error in getAllBorrowings: " + e.getMessage());
            // Return empty list instead of crashing
            return ResponseEntity.ok(List.of());
        }
    }

    // GET borrowings by user ID - FIXED VERSION
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BorrowingDTO>> getUserBorrowings(@PathVariable Long userId) {
        try {
            Optional<User> user = userService.getUserById(userId);
            if (user.isPresent()) {
                List<BorrowingDTO> dtoList = borrowingService.getUserBorrowings(user.get())
                        .stream()
                        .map(this::toDTOSafe) // Use safe method
                        .collect(Collectors.toList());
                return ResponseEntity.ok(dtoList);
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            System.err.println("Error in getUserBorrowings: " + e.getMessage());
            return ResponseEntity.ok(List.of());
        }
    }

    // GET active borrowings by user ID - FIXED VERSION
    @GetMapping("/user/{userId}/active")
    public ResponseEntity<List<BorrowingDTO>> getUserActiveBorrowings(@PathVariable Long userId) {
        try {
            Optional<User> user = userService.getUserById(userId);
            if (user.isPresent()) {
                List<BorrowingDTO> dtoList = borrowingService.getUserActiveBorrowings(user.get())
                        .stream()
                        .map(this::toDTOSafe) // Use safe method
                        .collect(Collectors.toList());
                return ResponseEntity.ok(dtoList);
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            System.err.println("Error in getUserActiveBorrowings: " + e.getMessage());
            return ResponseEntity.ok(List.of());
        }
    }

    // CHECK if user can borrow more books
    @GetMapping("/user/{userId}/can-borrow")
    public ResponseEntity<Map<String, Boolean>> canUserBorrow(@PathVariable Long userId) {
        Optional<User> user = userService.getUserById(userId);
        Map<String, Boolean> response = new HashMap<>();
        if (user.isPresent()) {
            boolean canBorrow = borrowingService.canUserBorrow(user.get());
            response.put("canBorrow", canBorrow);
            return ResponseEntity.ok(response);
        }
        response.put("canBorrow", false);
        return ResponseEntity.ok(response);
    }

    // BORROW a book
    @PostMapping("/borrow")
    public ResponseEntity<?> borrowBook(@RequestParam Long userId, @RequestParam Long bookId) {
        try {
            Optional<User> user = userService.getUserById(userId);
            Optional<Book> book = bookService.getBookById(bookId);
            if (user.isPresent() && book.isPresent()) {
                Borrowing borrowing = borrowingService.borrowBook(user.get(), book.get());
                return ResponseEntity.ok(toDTOSafe(borrowing));
            }
            return ResponseEntity.badRequest().body("User or book not found");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // RETURN a book
    @PostMapping("/return/{borrowingId}")
    public ResponseEntity<?> returnBook(@PathVariable Long borrowingId) {
        try {
            Borrowing borrowing = borrowingService.returnBook(borrowingId);
            return ResponseEntity.ok(toDTOSafe(borrowing));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // GET overdue borrowings - FIXED VERSION
    @GetMapping("/overdue")
    public ResponseEntity<List<BorrowingDTO>> getOverdueBorrowings() {
        try {
            List<Borrowing> overdueBorrowings = borrowingService.getOverdueBorrowings();
            List<BorrowingDTO> dtoList = overdueBorrowings.stream()
                    .map(this::toDTOSafe) // Use safe method
                    .collect(Collectors.toList());
            return ResponseEntity.ok(dtoList);
        } catch (Exception e) {
            System.err.println("Error in getOverdueBorrowings: " + e.getMessage());
            return ResponseEntity.ok(List.of());
        }
    }

    // GET borrowing by ID - FIXED VERSION
    @GetMapping("/{id}")
    public ResponseEntity<BorrowingDTO> getBorrowingById(@PathVariable Long id) {
        try {
            Optional<Borrowing> borrowing = borrowingService.getBorrowingById(id);
            return borrowing.map(b -> ResponseEntity.ok(toDTOSafe(b)))
                    .orElse(ResponseEntity.notFound().build());
        } catch (Exception e) {
            System.err.println("Error in getBorrowingById: " + e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }

    // TEMPORARY: Clean up orphaned borrowing records
    @DeleteMapping("/cleanup-orphaned")
    public ResponseEntity<Map<String, Object>> cleanupOrphanedBorrowings() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Borrowing> allBorrowings = borrowingService.getAllBorrowings();
            int deletedCount = 0;
            List<Long> deletedIds = new java.util.ArrayList<>();
            
            for (Borrowing borrowing : allBorrowings) {
                try {
                    // Try to access book and user - if it fails, the entity is missing
                    borrowing.getBook().getId();
                    borrowing.getUser().getId();
                } catch (Exception e) {
                    // This borrowing has missing references, delete it
                    borrowingService.deleteBorrowing(borrowing.getId());
                    deletedCount++;
                    deletedIds.add(borrowing.getId());
                    System.out.println("Deleted orphaned borrowing: " + borrowing.getId());
                }
            }
            
            response.put("message", "Cleanup completed");
            response.put("deletedCount", deletedCount);
            response.put("deletedIds", deletedIds);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            response.put("error", "Cleanup failed: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}