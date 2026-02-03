package com.mycompany.myapp.web.rest;

import com.mycompany.myapp.repository.SubtitleRepository;
import com.mycompany.myapp.service.SubtitleService;
import com.mycompany.myapp.service.dto.SubtitleDTO;
import com.mycompany.myapp.web.rest.errors.BadRequestAlertException;
import com.mycompany.myapp.web.rest.errors.ElasticsearchExceptionMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link com.mycompany.myapp.domain.Subtitle}.
 */
@RestController
@RequestMapping("/api/subtitles")
public class SubtitleResource {

    private static final Logger LOG = LoggerFactory.getLogger(SubtitleResource.class);

    private static final String ENTITY_NAME = "assistantWithVideoSubtitle";

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    private final SubtitleService subtitleService;

    private final SubtitleRepository subtitleRepository;

    public SubtitleResource(SubtitleService subtitleService, SubtitleRepository subtitleRepository) {
        this.subtitleService = subtitleService;
        this.subtitleRepository = subtitleRepository;
    }

    /**
     * {@code POST  /subtitles} : Create a new subtitle.
     *
     * @param subtitleDTO the subtitleDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new subtitleDTO, or with status {@code 400 (Bad Request)} if the subtitle has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<SubtitleDTO> createSubtitle(@Valid @RequestBody SubtitleDTO subtitleDTO) throws URISyntaxException {
        LOG.debug("REST request to save Subtitle : {}", subtitleDTO);
        if (subtitleDTO.getId() != null) {
            throw new BadRequestAlertException("A new subtitle cannot already have an ID", ENTITY_NAME, "idexists");
        }
        subtitleDTO = subtitleService.save(subtitleDTO);
        return ResponseEntity.created(new URI("/api/subtitles/" + subtitleDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, subtitleDTO.getId().toString()))
            .body(subtitleDTO);
    }

    /**
     * {@code PUT  /subtitles/:id} : Updates an existing subtitle.
     *
     * @param id the id of the subtitleDTO to save.
     * @param subtitleDTO the subtitleDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated subtitleDTO,
     * or with status {@code 400 (Bad Request)} if the subtitleDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the subtitleDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<SubtitleDTO> updateSubtitle(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody SubtitleDTO subtitleDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update Subtitle : {}, {}", id, subtitleDTO);
        if (subtitleDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, subtitleDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!subtitleRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        subtitleDTO = subtitleService.update(subtitleDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, subtitleDTO.getId().toString()))
            .body(subtitleDTO);
    }

    /**
     * {@code PATCH  /subtitles/:id} : Partial updates given fields of an existing subtitle, field will ignore if it is null
     *
     * @param id the id of the subtitleDTO to save.
     * @param subtitleDTO the subtitleDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated subtitleDTO,
     * or with status {@code 400 (Bad Request)} if the subtitleDTO is not valid,
     * or with status {@code 404 (Not Found)} if the subtitleDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the subtitleDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<SubtitleDTO> partialUpdateSubtitle(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody SubtitleDTO subtitleDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partial update Subtitle partially : {}, {}", id, subtitleDTO);
        if (subtitleDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, subtitleDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!subtitleRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<SubtitleDTO> result = subtitleService.partialUpdate(subtitleDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, subtitleDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /subtitles} : get all the subtitles.
     *
     * @param pageable the pagination information.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of subtitles in body.
     */
    @GetMapping("")
    public ResponseEntity<List<SubtitleDTO>> getAllSubtitles(@org.springdoc.core.annotations.ParameterObject Pageable pageable) {
        LOG.debug("REST request to get a page of Subtitles");
        Page<SubtitleDTO> page = subtitleService.findAll(pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /subtitles/:id} : get the "id" subtitle.
     *
     * @param id the id of the subtitleDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the subtitleDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<SubtitleDTO> getSubtitle(@PathVariable("id") Long id) {
        LOG.debug("REST request to get Subtitle : {}", id);
        Optional<SubtitleDTO> subtitleDTO = subtitleService.findOne(id);
        return ResponseUtil.wrapOrNotFound(subtitleDTO);
    }

    /**
     * {@code DELETE  /subtitles/:id} : delete the "id" subtitle.
     *
     * @param id the id of the subtitleDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSubtitle(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete Subtitle : {}", id);
        subtitleService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }

    /**
     * {@code SEARCH  /subtitles/_search?query=:query} : search for the subtitle corresponding
     * to the query.
     *
     * @param query the query of the subtitle search.
     * @param pageable the pagination information.
     * @return the result of the search.
     */
    @GetMapping("/_search")
    public ResponseEntity<List<SubtitleDTO>> searchSubtitles(
        @RequestParam("query") String query,
        @org.springdoc.core.annotations.ParameterObject Pageable pageable
    ) {
        LOG.debug("REST request to search for a page of Subtitles for query {}", query);
        try {
            Page<SubtitleDTO> page = subtitleService.search(query, pageable);
            HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
            return ResponseEntity.ok().headers(headers).body(page.getContent());
        } catch (RuntimeException e) {
            throw ElasticsearchExceptionMapper.mapException(e);
        }
    }
}
