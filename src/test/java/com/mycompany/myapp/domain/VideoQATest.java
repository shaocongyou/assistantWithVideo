package com.mycompany.myapp.domain;

import static com.mycompany.myapp.domain.VideoQATestSamples.*;
import static com.mycompany.myapp.domain.VideoTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.mycompany.myapp.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class VideoQATest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(VideoQA.class);
        VideoQA videoQA1 = getVideoQASample1();
        VideoQA videoQA2 = new VideoQA();
        assertThat(videoQA1).isNotEqualTo(videoQA2);

        videoQA2.setId(videoQA1.getId());
        assertThat(videoQA1).isEqualTo(videoQA2);

        videoQA2 = getVideoQASample2();
        assertThat(videoQA1).isNotEqualTo(videoQA2);
    }

    @Test
    void videoTest() {
        VideoQA videoQA = getVideoQARandomSampleGenerator();
        Video videoBack = getVideoRandomSampleGenerator();

        videoQA.setVideo(videoBack);
        assertThat(videoQA.getVideo()).isEqualTo(videoBack);

        videoQA.video(null);
        assertThat(videoQA.getVideo()).isNull();
    }
}
