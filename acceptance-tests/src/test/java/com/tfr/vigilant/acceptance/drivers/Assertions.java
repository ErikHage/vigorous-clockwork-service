package com.tfr.vigilant.acceptance.drivers;

import com.fasterxml.jackson.databind.JsonNode;
import com.tfr.vigilant.acceptance.support.ApiResponse;
import org.opentest4j.AssertionFailedError;

/**
 * Shared expectation primitives; the only file that imports an assertion library. Every
 * primitive takes a {@code what}, which opens its failure message.
 */
public final class Assertions {

    private Assertions() {
    }

    public static void expectStatus(ApiResponse response, int expected, String what) {
        if (response.status() != expected) {
            throw new AssertionFailedError(
                    failureMessage(what, "status " + expected, response), expected, response.status());
        }
    }

    public static void expectContentType(ApiResponse response, String expected, String what) {
        String actual = response.header("content-type");
        if (actual == null || !actual.startsWith(expected)) {
            throw new AssertionFailedError(
                    failureMessage(what, "content type " + expected + ", got " + actual, response),
                    expected, actual);
        }
    }

    /** The top-level JSON field {@code field} is the string {@code expected}. */
    public static void expectBodyField(ApiResponse response, String field, String expected, String what) {
        String actual = textField(response, field);
        if (!expected.equals(actual)) {
            throw new AssertionFailedError(
                    failureMessage(what, field + " = \"" + expected + "\"", response), expected, actual);
        }
    }

    /** The top-level JSON field {@code field} is a non-empty string, and returns it. */
    public static String expectNonEmptyStringField(ApiResponse response, String field, String what) {
        String actual = textField(response, field);
        if (actual == null || actual.isBlank()) {
            throw new AssertionFailedError(
                    failureMessage(what, field + " to be a non-empty string", response));
        }
        return actual;
    }

    /** For anything the driver has already computed. */
    public static void expectThat(boolean condition, String expectation, String actual, String what) {
        if (!condition) {
            throw new AssertionFailedError(
                    what + "\n  expected: " + expectation + "\n  actual:   " + actual);
        }
    }

    /** A DSL step was rejected before reaching the app, with a message naming the problem. */
    public static void expectRejectedBeforeTheService(IllegalArgumentException rejection, String expectedProblem) {
        if (rejection == null) {
            throw new AssertionFailedError("calling the step\n  expected: rejected with \""
                    + expectedProblem + "\"\n  actual:   it was accepted");
        }
        String message = rejection.getMessage();
        if (message == null || !message.contains(expectedProblem)) {
            throw new AssertionFailedError("calling the step\n  expected: rejected with \""
                    + expectedProblem + "\"\n  actual:   rejected with \"" + message + "\"",
                    expectedProblem, message);
        }
    }

    private static String textField(ApiResponse response, String field) {
        JsonNode body = response.body();
        if (body == null || !body.isObject()) return null;
        JsonNode value = body.get(field);
        return value == null || !value.isTextual() ? null : value.asText();
    }

    private static String failureMessage(String what, String expectation, ApiResponse response) {
        return what + "\n  expected: " + expectation + "\n  actual:   " + response.describe();
    }
}
