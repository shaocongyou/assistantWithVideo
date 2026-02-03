package com.mycompany.myapp.service;

import com.mycompany.myapp.domain.VideoQA;
import com.mycompany.myapp.repository.VideoQARepository;
import com.mycompany.myapp.repository.search.VideoQASearchRepository;
import com.mycompany.myapp.service.dto.VideoQADTO;
import com.mycompany.myapp.service.mapper.VideoQAMapper;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.mycompany.myapp.domain.VideoQA}.
 */
@Service
@Transactional
public class VideoQAService {

    private static final Logger LOG = LoggerFactory.getLogger(VideoQAService.class);

    private final VideoQARepository videoQARepository;

    private final VideoQAMapper videoQAMapper;

    private final VideoQASearchRepository videoQASearchRepository;

    public VideoQAService(
        VideoQARepository videoQARepository,
        VideoQAMapper videoQAMapper,
        VideoQASearchRepository videoQASearchRepository
    ) {
        this.videoQARepository = videoQARepository;
        this.videoQAMapper = videoQAMapper;
        this.videoQASearchRepository = videoQASearchRepository;
    }

    /**
     * Save a videoQA.
     *
     * @param videoQADTO the entity to save.
     * @return the persisted entity.
     */
    public VideoQADTO save(VideoQADTO videoQADTO) {
        LOG.debug("Request to save VideoQA : {}", videoQADTO);
        VideoQA videoQA = videoQAMapper.toEntity(videoQADTO);
        videoQA = videoQARepository.save(videoQA);
        videoQASearchRepository.index(videoQA);
        return videoQAMapper.toDto(videoQA);
    }

    /**
     * Update a videoQA.
     *
     * @param videoQADTO the entity to save.
     * @return the persisted entity.
     */
    public VideoQADTO update(VideoQADTO videoQADTO) {
        LOG.debug("Request to update VideoQA : {}", videoQADTO);
        VideoQA videoQA = videoQAMapper.toEntity(videoQADTO);
        videoQA = videoQARepository.save(videoQA);
        videoQASearchRepository.index(videoQA);
        return videoQAMapper.toDto(videoQA);
    }

    /**
     * Partially update a videoQA.
     *
     * @param videoQADTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<VideoQADTO> partialUpdate(VideoQADTO videoQADTO) {
        LOG.debug("Request to partially update VideoQA : {}", videoQADTO);

        return videoQARepository
            .findById(videoQADTO.getId())
            .map(existingVideoQA -> {
                videoQAMapper.partialUpdate(existingVideoQA, videoQADTO);

                return existingVideoQA;
            })
            .map(videoQARepository::save)
            .map(savedVideoQA -> {
                videoQASearchRepository.index(savedVideoQA);
                return savedVideoQA;
            })
            .map(videoQAMapper::toDto);
    }

    /**
     * Get all the videoQAS.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<VideoQADTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all VideoQAS");
        return videoQARepository.findAll(pageable).map(videoQAMapper::toDto);
    }

    /**
     * Get one videoQA by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<VideoQADTO> findOne(Long id) {
        LOG.debug("Request to get VideoQA : {}", id);
        return videoQARepository.findById(id).map(videoQAMapper::toDto);
    }

    /**
     * Delete the videoQA by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete VideoQA : {}", id);
        videoQARepository.deleteById(id);
        videoQASearchRepository.deleteFromIndexById(id);
    }

    /**
     * Search for the videoQA corresponding to the query.
     *
     * @param query the query of the search.
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<VideoQADTO> search(String query, Pageable pageable) {
        LOG.debug("Request to search for a page of VideoQAS for query {}", query);
        return videoQASearchRepository.search(query, pageable).map(videoQAMapper::toDto);
    }
}
