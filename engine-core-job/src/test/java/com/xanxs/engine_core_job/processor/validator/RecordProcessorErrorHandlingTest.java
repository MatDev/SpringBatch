package com.xanxs.engine_core_job.processor.validator;

import com.xanxs.engine_core_job.domain.model.ProcessedRecord;
import com.xanxs.engine_core_job.domain.model.TemplateConfig;
import com.xanxs.engine_core_job.error.JobErrorHandler;
import com.xanxs.engine_core_job.processor.FieldExtractor;
import com.xanxs.engine_core_job.reader.FileLine;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RecordProcessorErrorHandlingTest {

    private static final String EXECUTION_ID = "execution-123";
    private static final String LINE_CONTENT = "1001|Ana|TREINTA";

    @Test
    void stopRegistersDetailedErrorBeforeRethrowing() {
        TemplateConfig template = TemplateConfig.builder().onError("STOP").build();
        FieldExtractor fieldExtractor = mock(FieldExtractor.class);
        JobErrorHandler errorHandler = mock(JobErrorHandler.class);
        RecordValidator validator = (record, ignored) -> {
            throw new IllegalArgumentException("Campo age debe ser INTEGER");
        };
        when(fieldExtractor.extract(eq(LINE_CONTENT), eq(template), any()))
                .thenReturn(Map.of());

        RecordProcessor processor = new RecordProcessor(
                template, fieldExtractor, validator, errorHandler, EXECUTION_ID);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> processor.process(new FileLine(2, LINE_CONTENT)));

        assertTrue(exception.getMessage().contains("Error fatal en línea 2"));
        verify(errorHandler).register(
                eq(EXECUTION_ID),
                eq(2),
                eq(LINE_CONTENT),
                eq("Campo age debe ser INTEGER"),
                contains("IllegalArgumentException: Campo age debe ser INTEGER"));
    }

    @Test
    void continueReturnsErrorRecordWithoutRegisteringItPrematurely() {
        TemplateConfig template = TemplateConfig.builder().onError("CONTINUE").build();
        FieldExtractor fieldExtractor = mock(FieldExtractor.class);
        JobErrorHandler errorHandler = mock(JobErrorHandler.class);
        RecordValidator validator = (record, ignored) -> {
            throw new IllegalArgumentException("Campo age debe ser INTEGER");
        };
        when(fieldExtractor.extract(eq(LINE_CONTENT), eq(template), any()))
                .thenReturn(Map.of());

        RecordProcessor processor = new RecordProcessor(
                template, fieldExtractor, validator, errorHandler, EXECUTION_ID);

        ProcessedRecord record = processor.process(new FileLine(2, LINE_CONTENT));

        assertEquals(2, record.getLineNumber());
        assertEquals(LINE_CONTENT, record.getRawLine());
        assertTrue(record.isHasError());
        assertEquals("Campo age debe ser INTEGER", record.getErrorDescription());
        verifyNoInteractions(errorHandler);
    }
}
