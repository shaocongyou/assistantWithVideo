package com.mycompany.myapp.repository;

import com.mycompany.myapp.domain.Lecture;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Lecture entity.
 */
@SuppressWarnings("unused")
@Repository
public interface LectureRepository extends JpaRepository<Lecture, Long> {
    /**
     * 获取视频的所有讲稿（按版本号降序）
     */
    List<Lecture> findByVideoIdOrderByVersionDesc(Long videoId);

    /**
     * 获取视频的最新讲稿
     */
    Optional<Lecture> findByVideoIdAndIsLatestTrue(Long videoId);

    /**
     * 获取视频的最大版本号
     */
    @Query("SELECT MAX(l.version) FROM Lecture l WHERE l.video.id = :videoId")
    Optional<Integer> findMaxVersionByVideoId(Long videoId);

    /**
     * 分页获取视频的讲稿
     */
    Page<Lecture> findByVideoId(Long videoId, Pageable pageable);
}
