package com.mycompany.myapp.service.mapper;

import static com.mycompany.myapp.domain.LectureAsserts.*;
import static com.mycompany.myapp.domain.LectureTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LectureMapperTest {

    private LectureMapper lectureMapper;

    @BeforeEach
    void setUp() {
        lectureMapper = new LectureMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getLectureSample1();
        var actual = lectureMapper.toEntity(lectureMapper.toDto(expected));
        assertLectureAllPropertiesEquals(expected, actual);
    }
}
