package com.mycompany.myapp.domain;

import static com.mycompany.myapp.domain.LectureTestSamples.*;
import static com.mycompany.myapp.domain.VideoTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.mycompany.myapp.web.rest.TestUtil;
import org.junit.jupiter.api.Test;

class LectureTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Lecture.class);
        Lecture lecture1 = getLectureSample1();
        Lecture lecture2 = new Lecture();
        assertThat(lecture1).isNotEqualTo(lecture2);

        lecture2.setId(lecture1.getId());
        assertThat(lecture1).isEqualTo(lecture2);

        lecture2 = getLectureSample2();
        assertThat(lecture1).isNotEqualTo(lecture2);
    }

    @Test
    void videoTest() {
        Lecture lecture = getLectureRandomSampleGenerator();
        Video videoBack = getVideoRandomSampleGenerator();

        lecture.setVideo(videoBack);
        assertThat(lecture.getVideo()).isEqualTo(videoBack);

        lecture.video(null);
        assertThat(lecture.getVideo()).isNull();
    }
}
