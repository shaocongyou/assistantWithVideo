package com.mycompany.myapp.service;

import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.repository.VideoRepository;
import com.mycompany.myapp.repository.search.VideoSearchRepository;
import com.mycompany.myapp.service.dto.VideoDTO;
import com.mycompany.myapp.service.mapper.VideoMapper;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.mycompany.myapp.domain.Video}.
 */
@Service
@Transactional
public class VideoService {

    private static final Logger LOG = LoggerFactory.getLogger(VideoService.class);

    private final VideoRepository videoRepository;

    private final VideoMapper videoMapper;

    private final VideoSearchRepository videoSearchRepository;

    public VideoService(VideoRepository videoRepository, VideoMapper videoMapper, VideoSearchRepository videoSearchRepository) {
        this.videoRepository = videoRepository;
        this.videoMapper = videoMapper;
        this.videoSearchRepository = videoSearchRepository;
    }

    /**
     * Save a video.
     *
     * @param videoDTO the entity to save.
     * @return the persisted entity.
     */
    public VideoDTO save(VideoDTO videoDTO) {
        LOG.debug("Request to save Video : {}", videoDTO);
        Video video = videoMapper.toEntity(videoDTO);
        video = videoRepository.save(video);
        videoSearchRepository.index(video);
        return videoMapper.toDto(video);
    }

    /**
     * Update a video.
     *
     * @param videoDTO the entity to save.
     * @return the persisted entity.
     */
    public VideoDTO update(VideoDTO videoDTO) {
        LOG.debug("Request to update Video : {}", videoDTO);
        Video video = videoMapper.toEntity(videoDTO);
        video = videoRepository.save(video);
        videoSearchRepository.index(video);
        return videoMapper.toDto(video);
    }

    /**
     * Partially update a video.
     *
     * @param videoDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<VideoDTO> partialUpdate(VideoDTO videoDTO) {
        LOG.debug("Request to partially update Video : {}", videoDTO);

        return videoRepository
            .findById(videoDTO.getId())
            .map(existingVideo -> {
                videoMapper.partialUpdate(existingVideo, videoDTO);

                return existingVideo;
            })
            .map(videoRepository::save)
            .map(savedVideo -> {
                videoSearchRepository.index(savedVideo);
                return savedVideo;
            })
            .map(videoMapper::toDto);
    }

    /**
     * Get all the videos.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<VideoDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all Videos");
        return videoRepository.findAll(pageable).map(videoMapper::toDto);
    }

    /**
     * Get one video by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<VideoDTO> findOne(Long id) {
        LOG.debug("Request to get Video : {}", id);
        return videoRepository.findById(id).map(videoMapper::toDto);
    }

    /**
     * Delete the video by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete Video : {}", id);
        videoRepository.deleteById(id);
        videoSearchRepository.deleteFromIndexById(id);
    }

    /**
     * Search for the video corresponding to the query.
     *
     * @param query the query of the search.
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<VideoDTO> search(String query, Pageable pageable) {
        LOG.debug("Request to search for a page of Videos for query {}", query);
        return videoSearchRepository.search(query, pageable).map(videoMapper::toDto);
    }
}
