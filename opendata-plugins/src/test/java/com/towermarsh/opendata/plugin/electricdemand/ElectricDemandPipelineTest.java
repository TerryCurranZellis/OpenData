package com.towermarsh.opendata.plugin.electricdemand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.towermarsh.opendata.plugin.electric.NesoExtraction;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Regression tests for ElectricDemandPipeline behaviour.
 *
 * @author Terry Curran
 * @version 4.6.0
 */
class ElectricDemandPipelineTest {

    /** Temporary directory for demand pipeline source fixtures. */
    @TempDir
    Path directory;

    /**
     * Verifies that the implementation clean up removes working files.
     *
     * @throws Exception if clean up removes working files fails
     */
    @Test
    void cleanUpRemovesWorkingFiles() throws Exception {
        var work = Files.createDirectory(directory.resolve("work"));
        Files.writeString(work.resolve("a.csv"), "x");
        new NesoExtraction(work, List.of()).cleanUp();
        assertTrue(Files.notExists(work));
    }

    /**
     * Verifies that the implementation registration hook is discoverable by convention.
     */
    @Test
    void registrationHookIsDiscoverableByConvention() {
        assertEquals("electric-demand", new RegisterPlugin().pluginId());
    }
}
