package com.mycompany.myapp.service.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 提问请求 DTO
 * 用于用户针对视频提问的接口
 */
public class AskQuestionRequest {

    @NotNull
    private Long videoId;

    @NotNull
    private String userQuestion;

    public Long getVideoId() {
        return videoId;
    }

    public void setVideoId(Long videoId) {
        this.videoId = videoId;
    }

    public String getUserQuestion() {
        return userQuestion;
    }

    public void setUserQuestion(String userQuestion) {
        this.userQuestion = userQuestion;
    }

    @Override
    public String toString() {
        return (
            "AskQuestionRequest{" +
            "videoId=" +
            videoId +
            ", userQuestion='" +
            (userQuestion != null ? userQuestion.substring(0, Math.min(50, userQuestion.length())) + "..." : null) +
            "'" +
            "}"
        );
    }
}
