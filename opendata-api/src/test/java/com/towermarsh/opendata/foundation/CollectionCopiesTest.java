/*
 * Copyright © 2026 Terry Curran
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package com.towermarsh.opendata.foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.LinkedHashSet;
import org.junit.jupiter.api.Test;

/**
 * Verifies generic immutable copying of weather and other source-data lists.
 *
 * @author Terry Curran
 * @since 4.1.0
 * @version 4.4.0
 */
class CollectionCopiesTest {

    /**
     * A missing source list maps to an immutable empty list.
     */
    @Test
    void nullSourceReturnsEmptyList() {
        assertEquals(List.of(), CollectionCopies.<String>immutableOrEmpty(null));
    }

    /**
     * Copying isolates the resulting list from later source changes.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void sourceMutationsDoNotChangeSnapshot() {
        var source = new ArrayList<>(List.of("first"));
        var snapshot = CollectionCopies.immutableOrEmpty(source);
        source.add("second");
        assertEquals(List.of("first"), snapshot);
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("third"));
    }

    /**
     * Null elements are rejected rather than silently removed.
     */
    @Test
    @SuppressWarnings("ThrowableResultIgnored")
    void nullElementsAreRejected() {
        assertThrows(NullPointerException.class,
                () -> CollectionCopies.immutableOrEmpty(Arrays.asList("first", null)));
    }

    /**
     * A set is also accepted as a source of an immutable list snapshot.
     */
    @Test
    void sourceMayBeAnyCollection() {
        var source = new LinkedHashSet<>(List.of("one", "two"));
        assertEquals(List.of("one", "two"), CollectionCopies.immutableOrEmpty(source));
    }

    /**
     * A list of subtypes can be copied to a supertype list without casts.
     */
    @Test
    void subtypeListsAreAccepted() {
        List<Integer> input = List.of(1, 2, 3);
        List<Number> numbers = CollectionCopies.immutableOrEmpty(input);
        assertEquals(input, numbers);
    }
}
