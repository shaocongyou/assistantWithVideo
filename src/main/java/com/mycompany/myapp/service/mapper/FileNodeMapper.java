package com.mycompany.myapp.service.mapper;

import com.mycompany.myapp.domain.FileNode;
import com.mycompany.myapp.domain.User;
import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.service.dto.FileNodeDTO;
import com.mycompany.myapp.service.dto.UserDTO;
import com.mycompany.myapp.service.dto.VideoDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link FileNode} and its DTO {@link FileNodeDTO}.
 */
@Mapper(componentModel = "spring")
public interface FileNodeMapper extends EntityMapper<FileNodeDTO, FileNode> {
    @Mapping(target = "parent", source = "parent", qualifiedByName = "fileNodeId")
    @Mapping(target = "video", source = "video", qualifiedByName = "videoId")
    @Mapping(target = "user", source = "user", qualifiedByName = "userId")
    FileNodeDTO toDto(FileNode s);

    @Named("fileNodeId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    FileNodeDTO toDtoFileNodeId(FileNode fileNode);

    @Named("videoId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    VideoDTO toDtoVideoId(Video video);

    @Named("userId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    UserDTO toDtoUserId(User user);
}
