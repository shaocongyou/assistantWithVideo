package com.mycompany.myapp.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 创建文件节点请求 DTO
 */
public class CreateFileRequest {

    @NotBlank(message = "文件名称不能为空")
    private String name;

    private Long parentId; // null 表示根目录

    @NotNull(message = "必须关联视频")
    private Long videoId;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public Long getVideoId() {
        return videoId;
    }

    public void setVideoId(Long videoId) {
        this.videoId = videoId;
    }
}
