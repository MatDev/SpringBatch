package com.xanxs.engine_core_job.reader;

import com.xanxs.engine_core_job.domain.model.FieldConfig;
import com.xanxs.engine_core_job.domain.model.TemplateConfig;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FixedLengthLineMapperTest {

    @Test
    void extractsFixedFieldsAtConfiguredPositions() {
        TemplateConfig template = TemplateConfig.builder()
                .fileType("FIXED")
                .fields(List.of(
                        FieldConfig.builder().name("id").position(0).length(4).build(),
                        FieldConfig.builder().name("name").position(4).length(10).build(),
                        FieldConfig.builder().name("age").position(14).length(3).build()
                ))
                .build();

        Map<String, String> fields =
                new FixedLengthLineMapper(template).map("0001Ana       025");

        assertEquals("0001", fields.get("id"));
        assertEquals("Ana       ", fields.get("name"));
        assertEquals("025", fields.get("age"));
    }
}
