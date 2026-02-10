package com.mycompany.myapp.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

/**
 * A VideoQA.
 */
@Entity
@Table(name = "videoqa")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
@org.springframework.data.elasticsearch.annotations.Document(indexName = "videoqa")
@SuppressWarnings("common-java:DuplicatedBlocks")
public class VideoQA implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Lob
    @Column(name = "user_question", nullable = false)
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
    private String userQuestion;

    @Lob
    @Column(name = "ai_answer")
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
    private String aiAnswer;

    @Lob
    @Column(name = "image_urls")
    @org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
    private String imageUrls;

    @ManyToOne(optional = false)
    @NotNull
    @JsonIgnoreProperties(value = { "videoQAS", "subtitles", "lectures" }, allowSetters = true)
    private Video video;

    // jhipster-needle-entity-add-field - JHipster will add fields here

    public Long getId() {
        return this.id;
    }

    public VideoQA id(Long id) {
        this.setId(id);
        return this;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUserQuestion() {
        return this.userQuestion;
    }

    public VideoQA userQuestion(String userQuestion) {
        this.setUserQuestion(userQuestion);
        return this;
    }

    public void setUserQuestion(String userQuestion) {
        this.userQuestion = userQuestion;
    }

    public String getAiAnswer() {
        return this.aiAnswer;
    }

    public VideoQA aiAnswer(String aiAnswer) {
        this.setAiAnswer(aiAnswer);
        return this;
    }

    public void setAiAnswer(String aiAnswer) {
        this.aiAnswer = aiAnswer;
    }

    public String getImageUrls() {
        return this.imageUrls;
    }

    public VideoQA imageUrls(String imageUrls) {
        this.setImageUrls(imageUrls);
        return this;
    }

    public void setImageUrls(String imageUrls) {
        this.imageUrls = imageUrls;
    }

    public Video getVideo() {
        return this.video;
    }

    public void setVideo(Video video) {
        this.video = video;
    }

    public VideoQA video(Video video) {
        this.setVideo(video);
        return this;
    }

    // jhipster-needle-entity-add-getters-setters - JHipster will add getters and setters here

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof VideoQA)) {
            return false;
        }
        return getId() != null && getId().equals(((VideoQA) o).getId());
    }

    @Override
    public int hashCode() {
        // see https://vladmihalcea.com/how-to-implement-equals-and-hashcode-using-the-jpa-entity-identifier/
        return getClass().hashCode();
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "VideoQA{" +
            "id=" + getId() +
            ", userQuestion='" + getUserQuestion() + "'" +
            ", aiAnswer='" + getAiAnswer() + "'" +
            ", imageUrls='" + getImageUrls() + "'" +
            "}";
    }
}
