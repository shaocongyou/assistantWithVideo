package com.mycompany.myapp.service.dto;

import com.mycompany.myapp.domain.enumeration.FileNodeType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.Objects;

/**
 * A DTO for the {@link com.mycompany.myapp.domain.FileNode} entity.
 */
@SuppressWarnings("common-java:DuplicatedBlocks")
public class FileNodeDTO implements Serializable {

    private Long id;

    @NotNull
    @Schema(description = "节点名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotNull
    @Schema(description = "节点类型：文件夹或文件", requiredMode = Schema.RequiredMode.REQUIRED)
    private FileNodeType type;

    @Schema(description = "父节点（根目录为空）")
    private FileNodeDTO parent;

    @Schema(description = "关联的视频（仅文件类型有效）")
    private VideoDTO video;

    @NotNull
    @Schema(description = "所属用户")
    private UserDTO user;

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

    public FileNodeDTO getParent() {
        return parent;
    }

    public void setParent(FileNodeDTO parent) {
        this.parent = parent;
    }

    public VideoDTO getVideo() {
        return video;
    }

    public void setVideo(VideoDTO video) {
        this.video = video;
    }

    public UserDTO getUser() {
        return user;
    }

    public void setUser(UserDTO user) {
        this.user = user;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FileNodeDTO)) {
            return false;
        }

        FileNodeDTO fileNodeDTO = (FileNodeDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, fileNodeDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "FileNodeDTO{" +
            "id=" + getId() +
            ", name='" + getName() + "'" +
            ", type='" + getType() + "'" +
            ", parent=" + getParent() +
            ", video=" + getVideo() +
            ", user=" + getUser() +
            "}";
    }
}
