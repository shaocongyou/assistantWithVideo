package com.mycompany.myapp.repository;

import com.mycompany.myapp.domain.Subtitle;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Subtitle entity.
 */
@SuppressWarnings("unused")
@Repository
public interface SubtitleRepository extends JpaRepository<Subtitle, Long> {
    /**
     * 根据视频ID查找字幕
     */
    List<Subtitle> findByVideoId(Long videoId);

    /**
     * 根据视频ID查找第一条字幕（通常一个视频只有一条字幕）
     */
    Optional<Subtitle> findFirstByVideoId(Long videoId);
}
