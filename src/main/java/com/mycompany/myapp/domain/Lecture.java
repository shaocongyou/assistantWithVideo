package com.mycompany.myapp.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.mycompany.myapp.domain.enumeration.LectureSourceType;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.Instant;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A Lecture.
 */
@Entity
@Table(name = "lecture")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@org.springframework.data.elasticsearch.annotations.Document(indexName = "lecture")
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Lecture implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "version", nullable = false)
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Integer)
    private Integer version;

    @Lob
    @Column(name = "content", nullable = false)
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
    private String content;

    @Column(name = "summary")
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type")
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Keyword)
    private LectureSourceType sourceType;

    @Column(name = "related_qa_ids")
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
    private String relatedQaIds;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "is_latest")
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Boolean)
    private Boolean isLatest;

    @ManyToOne(optional = false)
    @NotNull
    @JsonIgnoreProperties(value = { "videoQAS", "subtitles", "lectures" }, allowSetters = true)
    private Video video;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Lecture id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getVersion() {
        return this.version;
    }

    public Lecture version(Integer version) {
        this.setVersion(version);
        return this;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public String getContent() {
        return this.content;
    }

    public Lecture content(String content) {
        this.setContent(content);
        return this;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSummary() {
        return this.summary;
    }

    public Lecture summary(String summary) {
        this.setSummary(summary);
        return this;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public LectureSourceType getSourceType() {
        return this.sourceType;
    }

    public Lecture sourceType(LectureSourceType sourceType) {
        this.setSourceType(sourceType);
        return this;
    }

    public void setSourceType(LectureSourceType sourceType) {
        this.sourceType = sourceType;
    }

    public String getRelatedQaIds() {
        return this.relatedQaIds;
    }

    public Lecture relatedQaIds(String relatedQaIds) {
        this.setRelatedQaIds(relatedQaIds);
        return this;
    }

    public void setRelatedQaIds(String relatedQaIds) {
        this.relatedQaIds = relatedQaIds;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Lecture createdAt(Instant createdAt) {
        this.setCreatedAt(createdAt);
        return this;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Boolean getIsLatest() {
        return this.isLatest;
    }

    public Lecture isLatest(Boolean isLatest) {
        this.setIsLatest(isLatest);
        return this;
    }

    public void setIsLatest(Boolean isLatest) {
        this.isLatest = isLatest;
    }

    public Video getVideo() {
        return this.video;
    }

    public void setVideo(Video video) {
        this.video = video;
    }

    public Lecture video(Video video) {
        this.setVideo(video);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Lecture)) {
            return false;
        }
        return getId() != null && getId().equals(((Lecture) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Lecture{" +
            "id=" + getId() +
            ", version=" + getVersion() +
            ", content='" + getContent() + "'" +
            ", summary='" + getSummary() + "'" +
            ", sourceType='" + getSourceType() + "'" +
            ", relatedQaIds='" + getRelatedQaIds() + "'" +
            ", createdAt='" + getCreatedAt() + "'" +
            ", isLatest='" + getIsLatest() + "'" +
            "}";
    }
}
