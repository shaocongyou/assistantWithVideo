package com.mycompany.myapp.service.dto;

import jakarta.persistence.Lob;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * A DTO for the {@link com.mycompany.myapp.domain.VideoQA} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class VideoQADTO implements Serializable {

    private Long id;

    @Lob
    private String userQuestion;

    @Lob
    private String aiAnswer;

    private List<String> imageUrls;

    @NotNull
    private VideoDTO video;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUserQuestion() {
        return userQuestion;
    }

    public void setUserQuestion(String userQuestion) {
        this.userQuestion = userQuestion;
    }

    public String getAiAnswer() {
        return aiAnswer;
    }

    public void setAiAnswer(String aiAnswer) {
        this.aiAnswer = aiAnswer;
    }

    public List<String> getImageUrls() {
        return imageUrls;
    }

    public void setImageUrls(List<String> imageUrls) {
        this.imageUrls = imageUrls;
    }

    public VideoDTO getVideo() {
        return video;
    }

    public void setVideo(VideoDTO video) {
        this.video = video;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof VideoQADTO)) {
            return false;
        }

        VideoQADTO videoQADTO = (VideoQADTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, videoQADTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "VideoQADTO{" +
            "id=" + getId() +
            ", userQuestion='" + getUserQuestion() + "'" +
            ", aiAnswer='" + getAiAnswer() + "'" +
            ", imageUrls=" + getImageUrls() +
            ", video=" + getVideo() +
            "}";
    }
}
