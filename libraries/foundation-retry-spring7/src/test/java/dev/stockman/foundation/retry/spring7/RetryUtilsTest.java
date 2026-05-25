package dev.stockman.foundation.retry.spring7;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RetryUtilsTest {

    /**
     * Test class for the `throwableList` method in the `RetryUtils` class.
     * <p>
     * The `throwableList` method takes a list of exception class names as strings
     * and converts them to throwable class objects
     * <p>
     * This test class ensures that the method works correctly for different scenarios.
     */

    @Test
    @DisplayName("It should convert a list of valid class names to a list of throwable classes")
    void testValidInput() {
        var throwableList = List.of("java.io.IOException", "java.net.SocketTimeoutException");

        var result = RetryUtils.throwableList(throwableList);

        assertEquals(2, result.size());
        assertEquals(IOException.class, result.get(0));
        assertEquals(SocketTimeoutException.class, result.get(1));
    }

    @Test
    @DisplayName("It should return an empty list when the input list is empty")
    void testEmptyList() {
        List<String> throwableList = List.of();

        var result = RetryUtils.throwableList(throwableList);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("It should return an empty list when the input is null")
    void testNull() {
        var result = RetryUtils.throwableList(null);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("It should throw an IllegalArgumentException when a class is not a subclass of Throwable")
    void testNonThrowableClass() {
        List<String> throwableList = List.of("java.lang.String");

        Exception exception = assertThrows(
                IllegalArgumentException.class,
                () -> RetryUtils.throwableList(throwableList)
        );

        assertTrue(exception.getMessage().contains("Class java.lang.String is not a subclass of java.lang.Throwable"));
    }
    
    @Test
    @DisplayName("It should throw an IllegalArgumentException when a class is not found")
    void testClassNotFound() {
        List<String> throwableList = List.of("java.lang.NoSuchClass");
        Exception exception = assertThrows(
                IllegalArgumentException.class,
                () -> RetryUtils.throwableList(throwableList)
        );

        assertTrue(exception.getMessage().contains("Class java.lang.NoSuchClass not found"));
    }

}