package com.mycompany.myapp.service.mapper;

import static com.mycompany.myapp.domain.SubtitleAsserts.*;
import static com.mycompany.myapp.domain.SubtitleTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SubtitleMapperTest {

    private SubtitleMapper subtitleMapper;

    @BeforeEach
    void setUp() {
        subtitleMapper = new SubtitleMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getSubtitleSample1();
        var actual = subtitleMapper.toEntity(subtitleMapper.toDto(expected));
        assertSubtitleAllPropertiesEquals(expected, actual);
    }
}
