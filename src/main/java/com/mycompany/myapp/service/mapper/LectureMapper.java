package com.mycompany.myapp.service.mapper;

import com.mycompany.myapp.domain.Lecture;
import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.service.dto.LectureDTO;
import com.mycompany.myapp.service.dto.VideoDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Lecture} and its DTO {@link LectureDTO}.
 */
@Mapper(componentModel = "spring")
public interface LectureMapper extends EntityMapper<LectureDTO, Lecture> {
    @Mapping(target = "video", source = "video", qualifiedByName = "videoId")
    LectureDTO toDto(Lecture s);

    @Named("videoId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    VideoDTO toDtoVideoId(Video video);
}
