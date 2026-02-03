package com.mycompany.myapp.domain;

import static com.mycompany.myapp.domain.SubtitleTestSamples.*;
import static com.mycompany.myapp.domain.VideoTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.mycompany.myapp.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class SubtitleTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Subtitle.class);
        Subtitle subtitle1 = getSubtitleSample1();
        Subtitle subtitle2 = new Subtitle();
        assertThat(subtitle1).isNotEqualTo(subtitle2);

        subtitle2.setId(subtitle1.getId());
        assertThat(subtitle1).isEqualTo(subtitle2);

        subtitle2 = getSubtitleSample2();
        assertThat(subtitle1).isNotEqualTo(subtitle2);
    }

    @Test
    void videoTest() {
        Subtitle subtitle = getSubtitleRandomSampleGenerator();
        Video videoBack = getVideoRandomSampleGenerator();

        subtitle.setVideo(videoBack);
        assertThat(subtitle.getVideo()).isEqualTo(videoBack);

        subtitle.video(null);
        assertThat(subtitle.getVideo()).isNull();
    }
}
