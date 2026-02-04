package com.mycompany.myapp.service;

import com.mycompany.myapp.domain.Lecture;
import com.mycompany.myapp.repository.LectureRepository;
import com.mycompany.myapp.repository.search.LectureSearchRepository;
import com.mycompany.myapp.service.dto.LectureDTO;
import com.mycompany.myapp.service.mapper.LectureMapper;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.mycompany.myapp.domain.Lecture}.
 */
@Service
@Transactional
public class LectureService {

    private static final Logger LOG = LoggerFactory.getLogger(LectureService.class);

    private final LectureRepository lectureRepository;

    private final LectureMapper lectureMapper;

    private final LectureSearchRepository lectureSearchRepository;

    public LectureService(
        LectureRepository lectureRepository,
        LectureMapper lectureMapper,
        LectureSearchRepository lectureSearchRepository
    ) {
        this.lectureRepository = lectureRepository;
        this.lectureMapper = lectureMapper;
        this.lectureSearchRepository = lectureSearchRepository;
    }

    /**
     * Save a lecture.
     *
     * @param lectureDTO the entity to save.
     * @return the persisted entity.
     */
    public LectureDTO save(LectureDTO lectureDTO) {
        LOG.debug("Request to save Lecture : {}", lectureDTO);
        Lecture lecture = lectureMapper.toEntity(lectureDTO);
        lecture = lectureRepository.save(lecture);
        lectureSearchRepository.index(lecture);
        return lectureMapper.toDto(lecture);
    }

    /**
     * Update a lecture.
     *
     * @param lectureDTO the entity to save.
     * @return the persisted entity.
     */
    public LectureDTO update(LectureDTO lectureDTO) {
        LOG.debug("Request to update Lecture : {}", lectureDTO);
        Lecture lecture = lectureMapper.toEntity(lectureDTO);
        lecture = lectureRepository.save(lecture);
        lectureSearchRepository.index(lecture);
        return lectureMapper.toDto(lecture);
    }

    /**
     * Partially update a lecture.
     *
     * @param lectureDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<LectureDTO> partialUpdate(LectureDTO lectureDTO) {
        LOG.debug("Request to partially update Lecture : {}", lectureDTO);

        return lectureRepository
            .findById(lectureDTO.getId())
            .map(existingLecture -> {
                lectureMapper.partialUpdate(existingLecture, lectureDTO);

                return existingLecture;
            })
            .map(lectureRepository::save)
            .map(savedLecture -> {
                lectureSearchRepository.index(savedLecture);
                return savedLecture;
            })
            .map(lectureMapper::toDto);
    }

    /**
     * Get all the lectures.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<LectureDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all Lectures");
        return lectureRepository.findAll(pageable).map(lectureMapper::toDto);
    }

    /**
     * Get one lecture by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<LectureDTO> findOne(Long id) {
        LOG.debug("Request to get Lecture : {}", id);
        return lectureRepository.findById(id).map(lectureMapper::toDto);
    }

    /**
     * Delete the lecture by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete Lecture : {}", id);
        lectureRepository.deleteById(id);
        lectureSearchRepository.deleteFromIndexById(id);
    }

    /**
     * Search for the lecture corresponding to the query.
     *
     * @param query the query of the search.
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<LectureDTO> search(String query, Pageable pageable) {
        LOG.debug("Request to search for a page of Lectures for query {}", query);
        return lectureSearchRepository.search(query, pageable).map(lectureMapper::toDto);
    }

    // ==================== 业务方法 ====================

    /**
     * Get all lectures by video id.
     */
    @Transactional(readOnly = true)
    public Page<LectureDTO> findByVideoId(Long videoId, Pageable pageable) {
        LOG.debug("Request to get Lectures by video id: {}", videoId);
        return lectureRepository.findByVideoId(videoId, pageable).map(lectureMapper::toDto);
    }

    /**
     * 创建新版本讲稿
     */
    public LectureDTO createLecture(
        Long videoId,
        String content,
        com.mycompany.myapp.domain.enumeration.LectureSourceType sourceType,
        String relatedQaIds
    ) {
        LOG.debug("Request to create Lecture for video: {}, sourceType: {}", videoId, sourceType);

        lectureRepository
            .findByVideoIdAndIsLatestTrue(videoId)
            .ifPresent(oldLatest -> {
                oldLatest.setIsLatest(false);
                lectureRepository.save(oldLatest);
                LOG.debug("Marked old lecture {} as not latest", oldLatest.getId());
            });

        int newVersion = lectureRepository.findMaxVersionByVideoId(videoId).orElse(0) + 1;

        Lecture lecture = new Lecture();
        lecture.setVersion(newVersion);
        lecture.setContent(content);
        lecture.setSourceType(sourceType);
        lecture.setRelatedQaIds(relatedQaIds);
        lecture.setCreatedAt(java.time.Instant.now());
        lecture.setIsLatest(true);

        com.mycompany.myapp.domain.Video video = new com.mycompany.myapp.domain.Video();
        video.setId(videoId);
        lecture.setVideo(video);

        lecture = lectureRepository.save(lecture);
        lectureSearchRepository.index(lecture);

        LOG.info("Created new lecture version {} for video {}", newVersion, videoId);
        return lectureMapper.toDto(lecture);
    }

    /**
     * 获取视频的最新讲稿
     */
    @Transactional(readOnly = true)
    public Optional<LectureDTO> getLatestLecture(Long videoId) {
        LOG.debug("Request to get latest Lecture for video: {}", videoId);
        return lectureRepository.findByVideoIdAndIsLatestTrue(videoId).map(lectureMapper::toDto);
    }

    /**
     * 获取视频的讲稿历史
     */
    @Transactional(readOnly = true)
    public java.util.List<LectureDTO> getLectureHistory(Long videoId) {
        LOG.debug("Request to get Lecture history for video: {}", videoId);
        return lectureRepository
            .findByVideoIdOrderByVersionDesc(videoId)
            .stream()
            .map(lectureMapper::toDto)
            .collect(java.util.stream.Collectors.toList());
    }
}
