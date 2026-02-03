package com.mycompany.myapp.service.mapper;

import com.mycompany.myapp.domain.Subtitle;
import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.service.dto.SubtitleDTO;
import com.mycompany.myapp.service.dto.VideoDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Subtitle} and its DTO {@link SubtitleDTO}.
 */
@Mapper(componentModel = "spring")
public interface SubtitleMapper extends EntityMapper<SubtitleDTO, Subtitle> {
    @Mapping(target = "video", source = "video", qualifiedByName = "videoId")
    SubtitleDTO toDto(Subtitle s);

    @Named("videoId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    VideoDTO toDtoVideoId(Video video);
}
