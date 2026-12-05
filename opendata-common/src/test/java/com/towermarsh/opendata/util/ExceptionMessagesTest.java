/*
 * Copyright © 2026 Terry Curran
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import com.towermarsh.opendata.foundation.ExceptionMessages;

/** Tests safe exception message extraction. @version 4.4.0
 * @author Terry Curran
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

    private static final class CircularThrowable extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private Throwable cause;

        /**
         * Creates a circular throwable instance.
         *
         * @param message message
         */
        CircularThrowable(final String message) {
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
