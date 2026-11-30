package com.seniorqc.api.tests;

import com.seniorqc.api.data.BookDataProviders;
import com.seniorqc.api.data.ExistingBook;
import com.seniorqc.api.services.BooksService;
import com.seniorqc.api.specs.Specs;
import io.qameta.allure.Description;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;

public class BookContractTest {

    private final BooksService books = new BooksService();

    @Test(dataProvider = "existingBooks", dataProviderClass = BookDataProviders.class,
            description = "GET existing book matches the Book contract")
    @Description("""
            Status, content type and body structure follow the OpenAPI document.
            The expected title and page count are behavior observed on the live API.""")
    public void existingBookMatchesContract(ExistingBook expected) {
        books.getById(expected.id()).then()
                .spec(Specs.okJson())
                .body(matchesJsonSchemaInClasspath("schemas/book.json"))
                .body("id", equalTo(expected.id()))
                .body("title", equalTo(expected.title()))
                .body("pageCount", equalTo(expected.pageCount()));
    }
}
