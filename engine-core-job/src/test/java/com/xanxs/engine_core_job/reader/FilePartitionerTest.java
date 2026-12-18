package com.xanxs.engine_core_job.reader;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.item.ExecutionContext;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FilePartitionerTest {

    @TempDir
    Path tempDir;

    @Test
    void partitionsPhysicalLinesIntoBalancedRanges() throws Exception {
        Path file = tempDir.resolve("input.txt");
        Files.write(file, List.of("a", "b", "c", "d", "e", "f", "g", "h", "i", "j"));

        Map<String, ExecutionContext> partitions =
                new FilePartitioner(file.toString(), StandardCharsets.UTF_8.name()).partition(3);

        assertEquals(3, partitions.size());
        assertRange(partitions.get("partition-0"), 1, 4);
        assertRange(partitions.get("partition-1"), 5, 7);
        assertRange(partitions.get("partition-2"), 8, 10);
    }

    @Test
    void doesNotCreateEmptyPartitionsWhenGridIsLargerThanFile() throws Exception {
        Path file = tempDir.resolve("small.txt");
        Files.write(file, List.of("only"));

        Map<String, ExecutionContext> partitions =
                new FilePartitioner(file.toString(), StandardCharsets.UTF_8.name()).partition(8);

        assertEquals(1, partitions.size());
        assertRange(partitions.get("partition-0"), 1, 1);
    }

    @Test
    void representsEmptyInputWithOneEmptyRange() throws Exception {
        Path file = tempDir.resolve("empty.txt");
        Files.writeString(file, "");

        Map<String, ExecutionContext> partitions =
                new FilePartitioner(file.toString(), StandardCharsets.UTF_8.name()).partition(8);

        assertEquals(1, partitions.size());
        assertRange(partitions.get("partition-0"), 1, 0);
    }

    private void assertRange(ExecutionContext context, long start, long end) {
        assertEquals(start, context.getLong("startLine"));
        assertEquals(end, context.getLong("endLine"));
    }
}
