package com.mycompany.myapp.domain;

import static com.mycompany.myapp.domain.LectureTestSamples.*;
import static com.mycompany.myapp.domain.SubtitleTestSamples.*;
import static com.mycompany.myapp.domain.VideoQATestSamples.*;
import static com.mycompany.myapp.domain.VideoTestSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.mycompany.myapp.web.rest.TestUtil;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class VideoTest {

    @Test
    void equalsVerifier() throws Exception {
        TestUtil.equalsVerifier(Video.class);
        Video video1 = getVideoSample1();
        Video video2 = new Video();
        assertThat(video1).isNotEqualTo(video2);

        video2.setId(video1.getId());
        assertThat(video1).isEqualTo(video2);

        video2 = getVideoSample2();
        assertThat(video1).isNotEqualTo(video2);
    }

    @Test
    void videoQATest() {
        Video video = getVideoRandomSampleGenerator();
        VideoQA videoQABack = getVideoQARandomSampleGenerator();

        video.addVideoQA(videoQABack);
        assertThat(video.getVideoQAS()).containsOnly(videoQABack);
        assertThat(videoQABack.getVideo()).isEqualTo(video);

        video.removeVideoQA(videoQABack);
        assertThat(video.getVideoQAS()).doesNotContain(videoQABack);
        assertThat(videoQABack.getVideo()).isNull();

        video.videoQAS(new HashSet<>(Set.of(videoQABack)));
        assertThat(video.getVideoQAS()).containsOnly(videoQABack);
        assertThat(videoQABack.getVideo()).isEqualTo(video);

        video.setVideoQAS(new HashSet<>());
        assertThat(video.getVideoQAS()).doesNotContain(videoQABack);
        assertThat(videoQABack.getVideo()).isNull();
    }

    @Test
    void subtitleTest() {
        Video video = getVideoRandomSampleGenerator();
        Subtitle subtitleBack = getSubtitleRandomSampleGenerator();

        video.addSubtitle(subtitleBack);
        assertThat(video.getSubtitles()).containsOnly(subtitleBack);
        assertThat(subtitleBack.getVideo()).isEqualTo(video);

        video.removeSubtitle(subtitleBack);
        assertThat(video.getSubtitles()).doesNotContain(subtitleBack);
        assertThat(subtitleBack.getVideo()).isNull();

        video.subtitles(new HashSet<>(Set.of(subtitleBack)));
        assertThat(video.getSubtitles()).containsOnly(subtitleBack);
        assertThat(subtitleBack.getVideo()).isEqualTo(video);

        video.setSubtitles(new HashSet<>());
        assertThat(video.getSubtitles()).doesNotContain(subtitleBack);
        assertThat(subtitleBack.getVideo()).isNull();
    }

    @Test
    void lecturesTest() {
        Video video = getVideoRandomSampleGenerator();
        Lecture lectureBack = getLectureRandomSampleGenerator();

        video.addLectures(lectureBack);
        assertThat(video.getLectures()).containsOnly(lectureBack);
        assertThat(lectureBack.getVideo()).isEqualTo(video);

        video.removeLectures(lectureBack);
        assertThat(video.getLectures()).doesNotContain(lectureBack);
        assertThat(lectureBack.getVideo()).isNull();

        video.lectures(new HashSet<>(Set.of(lectureBack)));
        assertThat(video.getLectures()).containsOnly(lectureBack);
        assertThat(lectureBack.getVideo()).isEqualTo(video);

        video.setLectures(new HashSet<>());
        assertThat(video.getLectures()).doesNotContain(lectureBack);
        assertThat(lectureBack.getVideo()).isNull();
    }
}
