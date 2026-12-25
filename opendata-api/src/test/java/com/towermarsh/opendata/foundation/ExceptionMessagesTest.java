/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Tests safe exception message extraction.
 * @author Terry Curran
 * @version 4.6.0
 */
class ExceptionMessagesTest {

    /**
     * Verifies that the implementation returns deepest cause message.
     */
    @Test
    void returnsDeepestCauseMessage() {
        var exception = new IllegalStateException("outer", new IllegalArgumentException("root"));
        assertEquals("root", ExceptionMessages.rootCauseMessage(exception));
    }

    /**
     * Verifies that the implementation uses class name when message is blank.
     */
    @Test
    void usesClassNameWhenMessageIsBlank() {
        assertEquals("IllegalArgumentException",
                ExceptionMessages.rootCauseMessage(new IllegalArgumentException(" ")));
    }

    /**
     * Verifies that the implementation terminates for circular cause chains.
     */
    @Test
    void terminatesForCircularCauseChains() {
        var first = new CircularThrowable("first");
        var second = new CircularThrowable("second");
        first.cause = second;
        second.cause = first;
        assertEquals("second", ExceptionMessages.rootCauseMessage(first));
    }

    /** Test exception with a mutable cause for constructing cyclic cause chains. */
    private static final class CircularThrowable extends RuntimeException {
        /** Serialization version identifier. */
        private static final long serialVersionUID = 1L;
        /** Cause returned by the overridden accessor, including cyclic references. */
        private Throwable cause;

        /**
         * Creates a circular throwable instance.
         *
         * @param message message
         */
        CircularThrowable( String message) {
            super(message, null);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public synchronized Throwable getCause() {
            return cause;
        }
    }
}
