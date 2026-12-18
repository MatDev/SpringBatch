package com.xanxs.engine_core_job.reader;

import com.xanxs.engine_core_job.domain.model.TemplateConfig;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.batch.item.ItemStreamException;
import org.springframework.batch.item.ItemStreamReader;

public class PartitionedFileItemReader implements ItemStreamReader<FileLine> {

    private final String filePath;
    private final TemplateConfig template;
    private final ThreadLocal<RangedFlatFileItemReader> readers = new ThreadLocal<>();

    public PartitionedFileItemReader(String filePath, TemplateConfig template) {
        this.filePath = filePath;
        this.template = template;
    }

    @Override
    public void open(ExecutionContext executionContext) throws ItemStreamException {
        String partitionFile = executionContext.getString("filePath", filePath);
        long startLine = executionContext.getLong("startLine", 1L);
        long endLine = executionContext.getLong("endLine", Long.MAX_VALUE);
        RangedFlatFileItemReader reader =
                new RangedFlatFileItemReader(partitionFile, startLine, endLine, template);
        reader.open(executionContext);
        readers.set(reader);
    }

    @Override
    public FileLine read() throws Exception {
        RangedFlatFileItemReader reader = currentReader();
        String content = reader.read();
        return content == null ? null : new FileLine(reader.getCurrentLineNumber(), content);
    }

    @Override
    public void update(ExecutionContext executionContext) {
        currentReader().update(executionContext);
    }

    @Override
    public void close() throws ItemStreamException {
        RangedFlatFileItemReader reader = readers.get();
        if (reader != null) {
            try {
                reader.close();
            } finally {
                readers.remove();
            }
        }
    }

    private RangedFlatFileItemReader currentReader() {
        RangedFlatFileItemReader reader = readers.get();
        if (reader == null) {
            throw new ItemStreamException("Reader de partición no inicializado");
        }
        return reader;
    }
}
