package com.mycompany.myapp.service.dto;

import com.mycompany.myapp.domain.enumeration.LectureSourceType;
import jakarta.persistence.Lob;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * A DTO for the {@link com.mycompany.myapp.domain.Lecture} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class LectureDTO implements Serializable {

    private Long id;

    @NotNull
    private Integer version;

    @Lob
    private String content;

    private String summary;

    private LectureSourceType sourceType;

    private String relatedQaIds;

    @NotNull
    private Instant createdAt;

    private Boolean isLatest;

    @NotNull
    private VideoDTO video;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public LectureSourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(LectureSourceType sourceType) {
        this.sourceType = sourceType;
    }

    public String getRelatedQaIds() {
        return relatedQaIds;
    }

    public void setRelatedQaIds(String relatedQaIds) {
        this.relatedQaIds = relatedQaIds;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Boolean getIsLatest() {
        return isLatest;
    }

    public void setIsLatest(Boolean isLatest) {
        this.isLatest = isLatest;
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
        if (!(o instanceof LectureDTO)) {
            return false;
        }

        LectureDTO lectureDTO = (LectureDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, lectureDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "LectureDTO{" +
            "id=" + getId() +
            ", version=" + getVersion() +
            ", content='" + getContent() + "'" +
            ", summary='" + getSummary() + "'" +
            ", sourceType='" + getSourceType() + "'" +
            ", relatedQaIds='" + getRelatedQaIds() + "'" +
            ", createdAt='" + getCreatedAt() + "'" +
            ", isLatest='" + getIsLatest() + "'" +
            ", video=" + getVideo() +
            "}";
    }
}
