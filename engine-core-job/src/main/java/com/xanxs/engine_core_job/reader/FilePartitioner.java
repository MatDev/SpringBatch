package com.xanxs.engine_core_job.reader;


import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.partition.support.Partitioner;
import org.springframework.batch.item.ExecutionContext;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class FilePartitioner implements Partitioner {

    private final String filePath;
    private final String encoding;

    public FilePartitioner(String filePath, String encoding) {
        this.filePath = filePath;
        this.encoding = encoding;
    }

    @Override
    public Map<String, ExecutionContext> partition(int gridSize) {
        log.info("Particionando archivo '{}' en {} partes", filePath, gridSize);

        long totalLines = countLines();
        log.info("Total de líneas en archivo: {}", totalLines);

        Map<String, ExecutionContext> partitions = new HashMap<>();

        if (gridSize < 1) {
            throw new IllegalArgumentException("gridSize debe ser mayor que cero");
        }

        int partitionCount = totalLines == 0
                ? 1
                : (int) Math.min(gridSize, totalLines);
        long linesPerPartition = totalLines / partitionCount;
        long remainder = totalLines % partitionCount;

        long startLine = 1;

        for (int i = 0; i < partitionCount; i++) {
            long partitionSize = linesPerPartition + (i < remainder ? 1 : 0);
            long endLine = startLine + partitionSize - 1;

            ExecutionContext context = new ExecutionContext();
            context.putString("filePath", filePath);
            context.putLong("startLine", startLine);
            context.putLong("endLine", endLine);
            context.putInt("partitionIndex", i);

            partitions.put("partition-" + i, context);

            log.debug("Partición {}: líneas {} → {}", i, startLine, endLine);

            startLine = endLine + 1;
        }

        return partitions;
    }

    private long countLines() {
        long count = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(filePath), Charset.forName(encoding)))) {
            String line;
            while ((line = reader.readLine()) != null) {
                count++;
            }
        } catch (IOException e) {
            throw new IllegalStateException(
                    "No se puede leer el archivo para particionar: " + filePath, e);
        }
        return count;
    }
}