package com.kelompok1.service;

import com.kelompok1.config.DatabaseHelper;
import com.kelompok1.model.Book;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVWriter;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BookService {
    public boolean addBook(Book book) {
        String sql = "INSERT INTO books (series_title, title, author, call_number, publisher, `collation`, language, isbn, classification, edition, total_copies, available_copies) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            bindBookFields(pstmt, book);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Book> getAllBooks(int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        List<Book> books = new ArrayList<>();
        String sql = "SELECT * FROM books ORDER BY book_id ASC LIMIT ? OFFSET ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, pageSize);
            pstmt.setInt(2, offset);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    books.add(mapResultSetToBook(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return books;
    }

    public List<Book> getAllBooksUnpaged() {
        List<Book> books = new ArrayList<>();
        String sql = "SELECT * FROM books ORDER BY book_id ASC";
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                books.add(mapResultSetToBook(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return books;
    }

    public Book getBookById(int bookId) {
        String sql = "SELECT * FROM books WHERE book_id = ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, bookId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToBook(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean updateBook(Book book) {
        String sql = "UPDATE books SET series_title = ?, title = ?, author = ?, call_number = ?, publisher = ?, `collation` = ?, language = ?, isbn = ?, classification = ?, edition = ?, total_copies = ?, available_copies = ? WHERE book_id = ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            bindBookFields(pstmt, book);
            pstmt.setInt(13, book.getBookId());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean deleteBook(int bookId) throws SQLException {
        String sql = "DELETE FROM books WHERE book_id = ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, bookId);
            return pstmt.executeUpdate() > 0;
        }
    }

    public List<Book> searchBooks(String query, int page, int pageSize) {
        int offset = (page - 1) * pageSize;
        List<Book> books = new ArrayList<>();
        String sql = "SELECT * FROM books WHERE title LIKE ? OR author LIKE ? OR classification LIKE ? OR isbn LIKE ? OR call_number LIKE ? OR publisher LIKE ? ORDER BY book_id ASC LIMIT ? OFFSET ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            String q = "%" + query + "%";
            for (int i = 1; i <= 6; i++) {
                pstmt.setString(i, q);
            }
            pstmt.setInt(7, pageSize);
            pstmt.setInt(8, offset);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    books.add(mapResultSetToBook(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return books;
    }

    public int getBooksCount(String query) {
        if (query == null || query.trim().isEmpty()) {
            return getTotalBooksCount();
        }
        String sql = "SELECT COUNT(*) FROM books WHERE title LIKE ? OR author LIKE ? OR classification LIKE ? OR isbn LIKE ? OR call_number LIKE ? OR publisher LIKE ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            String q = "%" + query.trim() + "%";
            for (int i = 1; i <= 6; i++) {
                pstmt.setString(i, q);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public int getTotalBooksCount() {
        String sql = "SELECT COUNT(*) FROM books";
        try (Connection conn = DatabaseHelper.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public List<Book> getTopBooks(int limit) {
        List<Book> books = new ArrayList<>();
        String sql = "SELECT b.*, COUNT(t.book_id) as checkout_count " +
                     "FROM books b " +
                     "LEFT JOIN transactions t ON b.book_id = t.book_id " +
                     "GROUP BY b.book_id " +
                     "ORDER BY checkout_count DESC LIMIT ?";
        try (Connection conn = DatabaseHelper.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, limit);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    books.add(mapResultSetToBook(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return books;
    }

    /**
     * Parses a CSV file (supporting both comma and semicolon delimiters and header mapping)
     * into a list of Book objects.
     */
    public static List<Book> parseBooksFromCsv(File csvFile) throws Exception {
        char separator = detectSeparator(csvFile);
        List<Book> books = new ArrayList<>();

        try (Reader reader = new InputStreamReader(new FileInputStream(csvFile), StandardCharsets.UTF_8);
             CSVReader csvReader = new CSVReaderBuilder(reader)
                 .withCSVParser(new CSVParserBuilder().withSeparator(separator).build())
                 .build()) {

            String[] header = csvReader.readNext();
            if (header == null) {
                return books;
            }

            Map<String, Integer> colIndex = new HashMap<>();
            for (int i = 0; i < header.length; i++) {
                String clean = header[i].replace("\uFEFF", "").trim().toLowerCase();
                colIndex.put(clean, i);
            }

            String[] row;
            while ((row = csvReader.readNext()) != null) {
                String title = getCol(row, colIndex, "title", "judul", "judul buku");
                if (title.isEmpty()) {
                    continue;
                }
                Book b = new Book();
                b.setTitle(title);
                b.setAuthor(getCol(row, colIndex, "author", "penulis", "sor"));
                b.setPublisher(getCol(row, colIndex, "publisher", "penerbit", "publisher_id"));
                b.setIsbn(getCol(row, colIndex, "isbn", "isbn_issn"));
                b.setCallNumber(getCol(row, colIndex, "call_number", "call number", "nomor panggil"));
                b.setClassification(getCol(row, colIndex, "classification", "klasifikasi"));
                b.setEdition(getCol(row, colIndex, "edition", "edisi"));
                b.setLanguage(getCol(row, colIndex, "language", "bahasa", "language_id"));
                b.setSeriesTitle(getCol(row, colIndex, "series_title", "seri"));
                b.setCollation(getCol(row, colIndex, "collation"));

                int total = parsePositiveInt(getCol(row, colIndex, "total_copies", "total", "jumlah salinan"), 3);
                int avail = parsePositiveInt(getCol(row, colIndex, "available_copies", "tersedia", "salinan tersedia"), total);
                if (avail > total) avail = total;
                b.setTotalCopies(total);
                b.setAvailableCopies(avail);
                books.add(b);
            }
        }
        return books;
    }

    /**
     * Imports books from a CSV file in a single batch transaction. Returns count of imported rows.
     */
    public int importBooksFromCsv(File csvFile) throws Exception {
        List<Book> books = parseBooksFromCsv(csvFile);
        if (books.isEmpty()) {
            return 0;
        }
        String sql = "INSERT INTO books (series_title, title, author, call_number, publisher, `collation`, language, isbn, classification, edition, total_copies, available_copies) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseHelper.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                for (Book b : books) {
                    bindBookFields(pstmt, b);
                    pstmt.addBatch();
                }
                pstmt.executeBatch();
                conn.commit();
                return books.size();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    /**
     * Exports the provided book list to a standard UTF-8 CSV file.
     */
    public static void writeBooksToCsv(List<Book> books, File csvFile) throws IOException {
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(csvFile), StandardCharsets.UTF_8);
             CSVWriter csvWriter = new CSVWriter(writer)) {
            csvWriter.writeNext(new String[]{
                "book_id", "title", "author", "publisher", "isbn",
                "call_number", "classification", "edition", "language",
                "series_title", "total_copies", "available_copies"
            });
            for (Book b : books) {
                csvWriter.writeNext(new String[]{
                    String.valueOf(b.getBookId()),
                    safe(b.getTitle()),
                    safe(b.getAuthor()),
                    safe(b.getPublisher()),
                    safe(b.getIsbn()),
                    safe(b.getCallNumber()),
                    safe(b.getClassification()),
                    safe(b.getEdition()),
                    safe(b.getLanguage()),
                    safe(b.getSeriesTitle()),
                    String.valueOf(b.getTotalCopies()),
                    String.valueOf(b.getAvailableCopies())
                });
            }
        }
    }

    public int exportBooksToCsv(File csvFile) throws IOException {
        List<Book> books = getAllBooksUnpaged();
        writeBooksToCsv(books, csvFile);
        return books.size();
    }

    private static char detectSeparator(File file) throws IOException {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String firstLine = br.readLine();
            if (firstLine == null) return ',';
            long semis = firstLine.chars().filter(c -> c == ';').count();
            long commas = firstLine.chars().filter(c -> c == ',').count();
            return semis > commas ? ';' : ',';
        }
    }

    private static String getCol(String[] row, Map<String, Integer> map, String... aliases) {
        for (String alias : aliases) {
            Integer idx = map.get(alias);
            if (idx != null && idx >= 0 && idx < row.length && row[idx] != null) {
                return row[idx].trim();
            }
        }
        return "";
    }

    private static int parsePositiveInt(String val, int fallback) {
        try {
            int parsed = Integer.parseInt(val);
            return parsed >= 0 ? parsed : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private void bindBookFields(PreparedStatement pstmt, Book book) throws SQLException {
        pstmt.setString(1, safe(book.getSeriesTitle()));
        pstmt.setString(2, safe(book.getTitle()));
        pstmt.setString(3, safe(book.getAuthor()));
        pstmt.setString(4, safe(book.getCallNumber()));
        pstmt.setString(5, safe(book.getPublisher()));
        pstmt.setString(6, safe(book.getCollation()));
        pstmt.setString(7, safe(book.getLanguage()));
        pstmt.setString(8, safe(book.getIsbn()));
        pstmt.setString(9, safe(book.getClassification()));
        pstmt.setString(10, safe(book.getEdition()));
        pstmt.setInt(11, book.getTotalCopies());
        pstmt.setInt(12, book.getAvailableCopies());
    }

    private Book mapResultSetToBook(ResultSet rs) throws SQLException {
        Book book = new Book();
        book.setBookId(rs.getInt("book_id"));
        book.setSeriesTitle(rs.getString("series_title"));
        book.setTitle(rs.getString("title"));
        book.setAuthor(rs.getString("author"));
        book.setCallNumber(rs.getString("call_number"));
        book.setPublisher(rs.getString("publisher"));
        book.setCollation(rs.getString("collation"));
        book.setLanguage(rs.getString("language"));
        book.setIsbn(rs.getString("isbn"));
        book.setClassification(rs.getString("classification"));
        book.setEdition(rs.getString("edition"));
        book.setTotalCopies(rs.getInt("total_copies"));
        book.setAvailableCopies(rs.getInt("available_copies"));
        book.setCreatedAt(rs.getString("created_at"));
        try {
            book.setCheckoutCount(rs.getInt("checkout_count"));
        } catch (SQLException e) {
            book.setCheckoutCount(0);
        }
        return book;
    }
}
