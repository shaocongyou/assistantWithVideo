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
}
