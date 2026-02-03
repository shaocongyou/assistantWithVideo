package com.mycompany.myapp.service.mapper;

import static com.mycompany.myapp.domain.VideoQAAsserts.*;
import static com.mycompany.myapp.domain.VideoQATestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VideoQAMapperTest {

    private VideoQAMapper videoQAMapper;

    @BeforeEach
    void setUp() {
        videoQAMapper = new VideoQAMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getVideoQASample1();
        var actual = videoQAMapper.toEntity(videoQAMapper.toDto(expected));
        assertVideoQAAllPropertiesEquals(expected, actual);
    }
}
