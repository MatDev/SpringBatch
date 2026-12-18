package com.xanxs.engine_core_job.reader;

import com.xanxs.engine_core_job.domain.model.TemplateConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.batch.item.ExecutionContext;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PartitionedFileItemReaderTest {

    @TempDir
    Path tempDir;

    @Test
    void readsEachPhysicalRangeConcurrentlyAndPreservesLineNumbers() throws Exception {
        Path file = tempDir.resolve("input.txt");
        Files.write(file, List.of("a", "", "c", "d"), StandardCharsets.UTF_8);
        TemplateConfig template = TemplateConfig.builder()
                .encoding(StandardCharsets.UTF_8.name())
                .skipEmptyLines(true)
                .build();
        var partitions = new FilePartitioner(file.toString(), StandardCharsets.UTF_8.name())
                .partition(2);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Callable<List<FileLine>>> tasks = new ArrayList<>();
            for (ExecutionContext context : partitions.values()) {
                tasks.add(() -> readPartition(file, template, context));
            }
            List<FileLine> lines = executor.invokeAll(tasks).stream()
                    .flatMap(future -> {
                        try {
                            return future.get().stream();
                        } catch (Exception exception) {
                            throw new RuntimeException(exception);
                        }
                    })
                    .sorted((left, right) -> Long.compare(left.lineNumber(), right.lineNumber()))
                    .toList();

            assertEquals(List.of(
                    new FileLine(1, "a"),
                    new FileLine(3, "c"),
                    new FileLine(4, "d")
            ), lines);
        } finally {
            executor.shutdownNow();
        }
    }

    private List<FileLine> readPartition(Path file,
                                         TemplateConfig template,
                                         ExecutionContext partition) throws Exception {
        PartitionedFileItemReader reader =
                new PartitionedFileItemReader(file.toString(), template);
        List<FileLine> result = new ArrayList<>();
        reader.open(partition);
        try {
            FileLine line;
            while ((line = reader.read()) != null) {
                result.add(line);
            }
        } finally {
            reader.close();
        }
        return result;
    }

    @Test
    void clampsSavedRestartPositionToEachPartitionRange() throws Exception {
        Path file = tempDir.resolve("restart.txt");
        Files.write(file, List.of("a", "b"), StandardCharsets.UTF_8);
        TemplateConfig template = TemplateConfig.builder()
                .encoding(StandardCharsets.UTF_8.name())
                .skipEmptyLines(true)
                .build();

        ExecutionContext partitionOne = new ExecutionContext();
        partitionOne.putString("filePath", file.toString());
        partitionOne.putLong("startLine", 1L);
        partitionOne.putLong("endLine", 1L);
        partitionOne.putLong("currentLine", 999L);

        List<FileLine> lines = readPartition(file, template, partitionOne);

        assertEquals(List.of(new FileLine(1, "a")), lines);
    }
}