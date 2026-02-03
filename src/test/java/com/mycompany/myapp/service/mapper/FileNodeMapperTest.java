package com.mycompany.myapp.service.mapper;

import static com.mycompany.myapp.domain.FileNodeAsserts.*;
import static com.mycompany.myapp.domain.FileNodeTestSamples.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FileNodeMapperTest {

    private FileNodeMapper fileNodeMapper;

    @BeforeEach
    void setUp() {
        fileNodeMapper = new FileNodeMapperImpl();
    }

    @Test
    void shouldConvertToDtoAndBack() {
        var expected = getFileNodeSample1();
        var actual = fileNodeMapper.toEntity(fileNodeMapper.toDto(expected));
        assertFileNodeAllPropertiesEquals(expected, actual);
    }
}
