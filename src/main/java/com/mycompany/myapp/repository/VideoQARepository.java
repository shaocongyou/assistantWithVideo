package com.mycompany.myapp.repository;

import com.mycompany.myapp.domain.VideoQA;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the VideoQA entity.
 */
@SuppressWarnings("unused")
@Repository
public interface VideoQARepository extends JpaRepository<VideoQA, Long> {
    /**
     * 分页获取视频的问答
     */
    Page<VideoQA> findByVideoId(Long videoId, Pageable pageable);
}
