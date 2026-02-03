package com.mycompany.myapp.service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.mycompany.myapp.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class SubtitleDTOTest {

    @Test
    void dtoEqualsVerifier() throws Exception {
        TestUtil.equalsVerifier(SubtitleDTO.class);
        SubtitleDTO subtitleDTO1 = new SubtitleDTO();
        subtitleDTO1.setId(1L);
        SubtitleDTO subtitleDTO2 = new SubtitleDTO();
        assertThat(subtitleDTO1).isNotEqualTo(subtitleDTO2);
        subtitleDTO2.setId(subtitleDTO1.getId());
        assertThat(subtitleDTO1).isEqualTo(subtitleDTO2);
        subtitleDTO2.setId(2L);
        assertThat(subtitleDTO1).isNotEqualTo(subtitleDTO2);
        subtitleDTO1.setId(null);
        assertThat(subtitleDTO1).isNotEqualTo(subtitleDTO2);
    }
}
