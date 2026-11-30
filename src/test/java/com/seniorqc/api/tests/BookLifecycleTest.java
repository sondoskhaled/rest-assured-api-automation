package com.seniorqc.api.tests;

import com.seniorqc.api.data.BookDataProviders;
import com.seniorqc.api.data.BookLifecycleData;
import com.seniorqc.api.models.Book;
import com.seniorqc.api.services.BooksService;
import com.seniorqc.api.specs.Specs;
import io.qameta.allure.Allure;
import io.qameta.allure.Description;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.testng.Assert.assertEquals;

public class BookLifecycleTest {

    private final BooksService books = new BooksService();

    @Test(dataProvider = "lifecycleBooks", dataProviderClass = BookDataProviders.class,
            description = "Book lifecycle: write requests are echoed but not persisted")
    @Description("""
            Sends POST, PUT and DELETE for one unused book ID and reads it back after each step.
            The API does not persist changes, so every GET is expected to return 404.
            The DELETE step verifies only the response: the book was never stored, so removal cannot be verified.""")
    public void verifyBookWriteBehavior(BookLifecycleData data) {
        int id = data.id();

        Allure.step("Baseline GET: book " + id + " does not exist (404)", () -> {
            books.getById(id).then().spec(Specs.notFound());
        });

        int bookId = Allure.step("POST: submit new book, response echoes it", () -> {
            return assertBookEchoed(books.create(data.bookToCreate()), data.bookToCreate()).id();
        });

        Allure.step("GET after POST: still 404, the book was not stored", () -> {
            books.getById(bookId).then().spec(Specs.notFound());
        });

        Allure.step("PUT: submit update for the same ID, response echoes it", () -> {
            assertBookEchoed(books.update(bookId, data.bookToUpdate()), data.bookToUpdate());
        });

        Allure.step("GET after PUT: still 404, the update was not stored", () -> {
            books.getById(bookId).then().spec(Specs.notFound());
        });

        Allure.step("DELETE: request accepted with 200 and an empty body", () -> {
            books.delete(bookId).then().spec(Specs.okEmpty());
        });

        Allure.step("GET after DELETE: 404 as in the baseline, so removal is not verifiable", () -> {
            books.getById(bookId).then().spec(Specs.notFound());
        });
    }

    private static Book assertBookEchoed(Response response, Book sent) {
        response.then()
                .spec(Specs.okJson())
                .body(matchesJsonSchemaInClasspath("schemas/book.json"));
        Book returned = response.as(Book.class);
        assertEquals(returned, sent, "Response body differs from the submitted book");
        return returned;
    }
}
