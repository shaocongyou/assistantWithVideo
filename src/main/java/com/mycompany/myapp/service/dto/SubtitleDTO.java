package com.mycompany.myapp.service.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Lob;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.Objects;

/**
 * A DTO for the {@link com.mycompany.myapp.domain.Subtitle} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class SubtitleDTO implements Serializable {

    private Long id;

    @Schema(description = "字幕内容", requiredMode = Schema.RequiredMode.REQUIRED)
    @Lob
    private String content;

    @NotNull
    private VideoDTO video;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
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
        if (!(o instanceof SubtitleDTO)) {
            return false;
        }

        SubtitleDTO subtitleDTO = (SubtitleDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, subtitleDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "SubtitleDTO{" +
            "id=" + getId() +
            ", content='" + getContent() + "'" +
            ", video=" + getVideo() +
            "}";
    }
}
