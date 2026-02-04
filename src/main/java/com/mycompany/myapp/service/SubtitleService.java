package com.mycompany.myapp.service;

import com.mycompany.myapp.domain.Subtitle;
import com.mycompany.myapp.repository.SubtitleRepository;
import com.mycompany.myapp.repository.search.SubtitleSearchRepository;
import com.mycompany.myapp.service.dto.SubtitleDTO;
import com.mycompany.myapp.service.mapper.SubtitleMapper;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.mycompany.myapp.domain.Subtitle}.
 */
@Service
@Transactional
public class SubtitleService {

    private static final Logger LOG = LoggerFactory.getLogger(SubtitleService.class);

    private final SubtitleRepository subtitleRepository;

    private final SubtitleMapper subtitleMapper;

    private final SubtitleSearchRepository subtitleSearchRepository;

    public SubtitleService(
        SubtitleRepository subtitleRepository,
        SubtitleMapper subtitleMapper,
        SubtitleSearchRepository subtitleSearchRepository
    ) {
        this.subtitleRepository = subtitleRepository;
        this.subtitleMapper = subtitleMapper;
        this.subtitleSearchRepository = subtitleSearchRepository;
    }

    /**
     * Save a subtitle.
     *
     * @param subtitleDTO the entity to save.
     * @return the persisted entity.
     */
    public SubtitleDTO save(SubtitleDTO subtitleDTO) {
        LOG.debug("Request to save Subtitle : {}", subtitleDTO);
        Subtitle subtitle = subtitleMapper.toEntity(subtitleDTO);
        subtitle = subtitleRepository.save(subtitle);
        subtitleSearchRepository.index(subtitle);
        return subtitleMapper.toDto(subtitle);
    }

    /**
     * Update a subtitle.
     *
     * @param subtitleDTO the entity to save.
     * @return the persisted entity.
     */
    public SubtitleDTO update(SubtitleDTO subtitleDTO) {
        LOG.debug("Request to update Subtitle : {}", subtitleDTO);
        Subtitle subtitle = subtitleMapper.toEntity(subtitleDTO);
        subtitle = subtitleRepository.save(subtitle);
        subtitleSearchRepository.index(subtitle);
        return subtitleMapper.toDto(subtitle);
    }

    /**
     * Partially update a subtitle.
     *
     * @param subtitleDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<SubtitleDTO> partialUpdate(SubtitleDTO subtitleDTO) {
        LOG.debug("Request to partially update Subtitle : {}", subtitleDTO);

        return subtitleRepository
            .findById(subtitleDTO.getId())
            .map(existingSubtitle -> {
                subtitleMapper.partialUpdate(existingSubtitle, subtitleDTO);

                return existingSubtitle;
            })
            .map(subtitleRepository::save)
            .map(savedSubtitle -> {
                subtitleSearchRepository.index(savedSubtitle);
                return savedSubtitle;
            })
            .map(subtitleMapper::toDto);
    }

    /**
     * Get all the subtitles.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<SubtitleDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all Subtitles");
        return subtitleRepository.findAll(pageable).map(subtitleMapper::toDto);
    }

    /**
     * Get one subtitle by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<SubtitleDTO> findOne(Long id) {
        LOG.debug("Request to get Subtitle : {}", id);
        return subtitleRepository.findById(id).map(subtitleMapper::toDto);
    }

    /**
     * Delete the subtitle by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete Subtitle : {}", id);
        subtitleRepository.deleteById(id);
        subtitleSearchRepository.deleteFromIndexById(id);
    }

    /**
     * Search for the subtitle corresponding to the query.
     *
     * @param query the query of the search.
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<SubtitleDTO> search(String query, Pageable pageable) {
        LOG.debug("Request to search for a page of Subtitles for query {}", query);
        return subtitleSearchRepository.search(query, pageable).map(subtitleMapper::toDto);
    }

    // ==================== 业务方法 ====================

    /**
     * 根据视频ID获取字幕内容
     */
    @Transactional(readOnly = true)
    public String getSubtitleContentByVideoId(Long videoId) {
        LOG.debug("Request to get subtitle content for video: {}", videoId);
        return subtitleRepository.findFirstByVideoId(videoId).map(subtitle -> subtitle.getContent()).orElse(null);
    }

    /**
     * 根据视频ID获取字幕
     */
    @Transactional(readOnly = true)
    public Optional<SubtitleDTO> findByVideoId(Long videoId) {
        LOG.debug("Request to get subtitle for video: {}", videoId);
        return subtitleRepository.findFirstByVideoId(videoId).map(subtitleMapper::toDto);
    }
}
