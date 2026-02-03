package com.mycompany.myapp.service.mapper;

import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.domain.VideoQA;
import com.mycompany.myapp.service.dto.VideoDTO;
import com.mycompany.myapp.service.dto.VideoQADTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link VideoQA} and its DTO {@link VideoQADTO}.
 */
@Mapper(componentModel = "spring")
public interface VideoQAMapper extends EntityMapper<VideoQADTO, VideoQA> {
    @Mapping(target = "video", source = "video", qualifiedByName = "videoId")
    VideoQADTO toDto(VideoQA s);

    @Named("videoId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    VideoDTO toDtoVideoId(Video video);
}
