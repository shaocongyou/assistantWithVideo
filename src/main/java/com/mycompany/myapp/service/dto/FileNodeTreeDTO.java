package com.mycompany.myapp.service.dto;

import com.mycompany.myapp.domain.enumeration.FileNodeType;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件树节点 DTO（树形结构）
 */
public class FileNodeTreeDTO {

    private Long id;
    private String name;
    private FileNodeType type;
    private Long videoId;
    private List<FileNodeTreeDTO> children = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public FileNodeType getType() {
        return type;
    }

    public void setType(FileNodeType type) {
        this.type = type;
    }

    public Long getVideoId() {
        return videoId;
    }

    public void setVideoId(Long videoId) {
        this.videoId = videoId;
    }

    public List<FileNodeTreeDTO> getChildren() {
        return children;
    }

    public void setChildren(List<FileNodeTreeDTO> children) {
        this.children = children;
    }
}
