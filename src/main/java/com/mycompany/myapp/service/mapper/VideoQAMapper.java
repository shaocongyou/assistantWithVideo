package com.mycompany.myapp.service.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.domain.VideoQA;
import com.mycompany.myapp.service.dto.VideoDTO;
import com.mycompany.myapp.service.dto.VideoQADTO;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.mapstruct.*;
import org.springframework.util.StringUtils;

/**
 * Mapper for the entity {@link VideoQA} and its DTO {@link VideoQADTO}.
 */
@Mapper(componentModel = "spring")
public interface VideoQAMapper extends EntityMapper<VideoQADTO, VideoQA> {
    ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Mapping(target = "imageUrls", source = "imageUrls", qualifiedByName = "imageUrlsFromJson")
    @Mapping(target = "video", source = "video", qualifiedByName = "videoId")
    VideoQADTO toDto(VideoQA s);

    @Mapping(target = "imageUrls", source = "imageUrls", qualifiedByName = "imageUrlsToJson")
    VideoQA toEntity(VideoQADTO videoQADTO);

    @Named("imageUrlsFromJson")
    default List<String> imageUrlsFromJson(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyList();
        }
        try {
            return OBJECT_MAPPER.readValue(json, OBJECT_MAPPER.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    @Named("imageUrlsToJson")
    default String imageUrlsToJson(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return null;
        }
        List<String> normalized = imageUrls.stream().filter(StringUtils::hasText).map(String::trim).distinct().collect(Collectors.toList());
        if (normalized.isEmpty()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(normalized);
        } catch (Exception e) {
            return null;
        }
    }

    default List<String> map(String imageUrlsJson) {
        return imageUrlsFromJson(imageUrlsJson);
    }

    default String map(List<String> imageUrls) {
        return imageUrlsToJson(imageUrls);
    }

    @Named("videoId")
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    VideoDTO toDtoVideoId(Video video);
}
