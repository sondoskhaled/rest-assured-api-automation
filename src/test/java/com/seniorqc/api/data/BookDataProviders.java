package com.seniorqc.api.data;

import com.seniorqc.api.utils.TestDataReader;
import org.testng.annotations.DataProvider;

import java.util.Arrays;

/** TestNG data providers backed by the JSON files under {@code testdata/}. */
public final class BookDataProviders {

    private BookDataProviders() {
    }

    @DataProvider
    public static Object[][] lifecycleBooks() {
        return rows(TestDataReader.read("testdata/book-lifecycle.json", BookLifecycleData[].class));
    }

    @DataProvider
    public static Object[][] existingBooks() {
        return rows(TestDataReader.read("testdata/existing-books.json", ExistingBook[].class));
    }

    @DataProvider
    public static Object[][] missingBookIds() {
        return rows(TestDataReader.read("testdata/missing-book-ids.json", Integer[].class));
    }

    private static Object[][] rows(Object[] records) {
        return Arrays.stream(records).map(record -> new Object[]{record}).toArray(Object[][]::new);
    }
}
