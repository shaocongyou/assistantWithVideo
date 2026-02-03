package com.mycompany.myapp.service.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.mycompany.myapp.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class VideoQADTOTest {

    @Test
    void dtoEqualsVerifier() throws Exception {
        TestUtil.equalsVerifier(VideoQADTO.class);
        VideoQADTO videoQADTO1 = new VideoQADTO();
        videoQADTO1.setId(1L);
        VideoQADTO videoQADTO2 = new VideoQADTO();
        assertThat(videoQADTO1).isNotEqualTo(videoQADTO2);
        videoQADTO2.setId(videoQADTO1.getId());
        assertThat(videoQADTO1).isEqualTo(videoQADTO2);
        videoQADTO2.setId(2L);
        assertThat(videoQADTO1).isNotEqualTo(videoQADTO2);
        videoQADTO1.setId(null);
        assertThat(videoQADTO1).isNotEqualTo(videoQADTO2);
    }
}
