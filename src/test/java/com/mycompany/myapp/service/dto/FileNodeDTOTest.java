package com.mycompany.myapp.service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.mycompany.myapp.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class FileNodeDTOTest {

    @Test
    void dtoEqualsVerifier() throws Exception {
        TestUtil.equalsVerifier(FileNodeDTO.class);
        FileNodeDTO fileNodeDTO1 = new FileNodeDTO();
        fileNodeDTO1.setId(1L);
        FileNodeDTO fileNodeDTO2 = new FileNodeDTO();
        assertThat(fileNodeDTO1).isNotEqualTo(fileNodeDTO2);
        fileNodeDTO2.setId(fileNodeDTO1.getId());
        assertThat(fileNodeDTO1).isEqualTo(fileNodeDTO2);
        fileNodeDTO2.setId(2L);
        assertThat(fileNodeDTO1).isNotEqualTo(fileNodeDTO2);
        fileNodeDTO1.setId(null);
        assertThat(fileNodeDTO1).isNotEqualTo(fileNodeDTO2);
    }
}
