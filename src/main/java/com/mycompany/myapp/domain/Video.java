package com.mycompany.myapp.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A Video.
 */
@Entity
@Table(name = "video")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@org.springframework.data.elasticsearch.annotations.Document(indexName = "video")
@SuppressWarnings("common-java:DuplicatedBlocks")
public class Video implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotNull
    @Column(name = "title", nullable = false)
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
    private String title;

    @Column(name = "description")
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
    private String description;

    @Column(name = "file_path")
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
    private String filePath;

    @Column(name = "file_name")
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
    private String fileName;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "duration")
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Integer)
    private Integer duration;

    @Column(name = "status")
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
    private String status;

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "video")
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
    @org.springframework.data.annotation.Transient
    @JsonIgnoreProperties(value = { "video" }, allowSetters = true)
    private Set<VideoQA> videoQAS = new HashSet<>();

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "video")
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
    @org.springframework.data.annotation.Transient
    @JsonIgnoreProperties(value = { "video" }, allowSetters = true)
    private Set<Subtitle> subtitles = new HashSet<>();

    @OneToMany(fetch = FetchType.LAZY, mappedBy = "video")
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
    @org.springframework.data.annotation.Transient
    @JsonIgnoreProperties(value = { "video" }, allowSetters = true)
    private Set<Lecture> lectures = new HashSet<>();

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public Video id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return this.title;
    }

    public Video title(String title) {
        this.setTitle(title);
        return this;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return this.description;
    }

    public Video description(String description) {
        this.setDescription(description);
        return this;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getFilePath() {
        return this.filePath;
    }

    public Video filePath(String filePath) {
        this.setFilePath(filePath);
        return this;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getFileName() {
        return this.fileName;
    }

    public Video fileName(String fileName) {
        this.setFileName(fileName);
        return this;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Long getFileSize() {
        return this.fileSize;
    }

    public Video fileSize(Long fileSize) {
        this.setFileSize(fileSize);
        return this;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public Integer getDuration() {
        return this.duration;
    }

    public Video duration(Integer duration) {
        this.setDuration(duration);
        return this;
    }

    public void setDuration(Integer duration) {
        this.duration = duration;
    }

    public String getStatus() {
        return this.status;
    }

    public Video status(String status) {
        this.setStatus(status);
        return this;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Set<VideoQA> getVideoQAS() {
        return this.videoQAS;
    }

    public void setVideoQAS(Set<VideoQA> videoQAS) {
        if (this.videoQAS != null) {
            this.videoQAS.forEach(i -> i.setVideo(null));
        }
        if (videoQAS != null) {
            videoQAS.forEach(i -> i.setVideo(this));
        }
        this.videoQAS = videoQAS;
    }

    public Video videoQAS(Set<VideoQA> videoQAS) {
        this.setVideoQAS(videoQAS);
        return this;
    }

    public Video addVideoQA(VideoQA videoQA) {
        this.videoQAS.add(videoQA);
        videoQA.setVideo(this);
        return this;
    }

    public Video removeVideoQA(VideoQA videoQA) {
        this.videoQAS.remove(videoQA);
        videoQA.setVideo(null);
        return this;
    }

    public Set<Subtitle> getSubtitles() {
        return this.subtitles;
    }

    public void setSubtitles(Set<Subtitle> subtitles) {
        if (this.subtitles != null) {
            this.subtitles.forEach(i -> i.setVideo(null));
        }
        if (subtitles != null) {
            subtitles.forEach(i -> i.setVideo(this));
        }
        this.subtitles = subtitles;
    }

    public Video subtitles(Set<Subtitle> subtitles) {
        this.setSubtitles(subtitles);
        return this;
    }

    public Video addSubtitle(Subtitle subtitle) {
        this.subtitles.add(subtitle);
        subtitle.setVideo(this);
        return this;
    }

    public Video removeSubtitle(Subtitle subtitle) {
        this.subtitles.remove(subtitle);
        subtitle.setVideo(null);
        return this;
    }

    public Set<Lecture> getLectures() {
        return this.lectures;
    }

    public void setLectures(Set<Lecture> lectures) {
        if (this.lectures != null) {
            this.lectures.forEach(i -> i.setVideo(null));
        }
        if (lectures != null) {
            lectures.forEach(i -> i.setVideo(this));
        }
        this.lectures = lectures;
    }

    public Video lectures(Set<Lecture> lectures) {
        this.setLectures(lectures);
        return this;
    }

    public Video addLectures(Lecture lecture) {
        this.lectures.add(lecture);
        lecture.setVideo(this);
        return this;
    }

    public Video removeLectures(Lecture lecture) {
        this.lectures.remove(lecture);
        lecture.setVideo(null);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Video)) {
            return false;
        }
        return getId() != null && getId().equals(((Video) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "Video{" +
            "id=" + getId() +
            ", title='" + getTitle() + "'" +
            ", description='" + getDescription() + "'" +
            ", filePath='" + getFilePath() + "'" +
            ", fileName='" + getFileName() + "'" +
            ", fileSize=" + getFileSize() +
            ", duration=" + getDuration() +
            ", status='" + getStatus() + "'" +
            "}";
    }
}
