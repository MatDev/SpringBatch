package com.xanxs.engine_core_job.job.definition;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GenericFileJobCounterTest {

    @Test
    void countsValidAndErrorRecordsWithoutMasterStep() {
        GenericFileJob.JobCounters counters =
                GenericFileJob.calculateCounters(2, 1);

        assertEquals(2, counters.totalRecords());
        assertEquals(1, counters.successRecords());
        assertEquals(1, counters.errorRecords());
    }

    @Test
    void clampsErrorCountToTotalRecords() {
        GenericFileJob.JobCounters counters =
                GenericFileJob.calculateCounters(1, 5);

        assertEquals(1, counters.totalRecords());
        assertEquals(0, counters.successRecords());
        assertEquals(1, counters.errorRecords());
    }

    @Test
    void neverReturnsNegativeCounters() {
        GenericFileJob.JobCounters counters =
                GenericFileJob.calculateCounters(-3, -2);

        assertEquals(0, counters.totalRecords());
        assertEquals(0, counters.successRecords());
        assertEquals(0, counters.errorRecords());
    }
}
