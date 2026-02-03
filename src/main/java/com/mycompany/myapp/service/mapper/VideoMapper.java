package com.mycompany.myapp.service.mapper;

import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.service.dto.VideoDTO;
import org.mapstruct.*;

/**
 * Mapper for the entity {@link Video} and its DTO {@link VideoDTO}.
 */
@Mapper(componentModel = "spring")
public interface VideoMapper extends EntityMapper<VideoDTO, Video> {}
