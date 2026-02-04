package com.mycompany.myapp.web.rest;

import com.mycompany.myapp.repository.LectureRepository;
import com.mycompany.myapp.service.LectureService;
import com.mycompany.myapp.service.dto.LectureDTO;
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
 * REST controller for managing {@link com.mycompany.myapp.domain.Lecture}.
 */
@RestController
@RequestMapping("/api/lectures")
public class LectureResource {

    private static final Logger LOG = LoggerFactory.getLogger(LectureResource.class);

    private static final String ENTITY_NAME = "assistantWithVideoLecture";

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    private final LectureService lectureService;

    private final LectureRepository lectureRepository;

    public LectureResource(LectureService lectureService, LectureRepository lectureRepository) {
        this.lectureService = lectureService;
        this.lectureRepository = lectureRepository;
    }

    /**
     * {@code POST  /lectures} : Create a new lecture.
     *
     * @param lectureDTO the lectureDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new lectureDTO, or with status {@code 400 (Bad Request)} if the lecture has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<LectureDTO> createLecture(@Valid @RequestBody LectureDTO lectureDTO) throws URISyntaxException {
        LOG.debug("REST request to save Lecture : {}", lectureDTO);
        if (lectureDTO.getId() != null) {
            throw new BadRequestAlertException("A new lecture cannot already have an ID", ENTITY_NAME, "idexists");
        }
        lectureDTO = lectureService.save(lectureDTO);
        return ResponseEntity.created(new URI("/api/lectures/" + lectureDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, lectureDTO.getId().toString()))
            .body(lectureDTO);
    }

    /**
     * {@code PUT  /lectures/:id} : Updates an existing lecture.
     *
     * @param id the id of the lectureDTO to save.
     * @param lectureDTO the lectureDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated lectureDTO,
     * or with status {@code 400 (Bad Request)} if the lectureDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the lectureDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<LectureDTO> updateLecture(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody LectureDTO lectureDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update Lecture : {}, {}", id, lectureDTO);
        if (lectureDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, lectureDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!lectureRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        lectureDTO = lectureService.update(lectureDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, lectureDTO.getId().toString()))
            .body(lectureDTO);
    }

    /**
     * {@code PATCH  /lectures/:id} : Partial updates given fields of an existing lecture, field will ignore if it is null
     *
     * @param id the id of the lectureDTO to save.
     * @param lectureDTO the lectureDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated lectureDTO,
     * or with status {@code 400 (Bad Request)} if the lectureDTO is not valid,
     * or with status {@code 404 (Not Found)} if the lectureDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the lectureDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<LectureDTO> partialUpdateLecture(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody LectureDTO lectureDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partial update Lecture partially : {}, {}", id, lectureDTO);
        if (lectureDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, lectureDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!lectureRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<LectureDTO> result = lectureService.partialUpdate(lectureDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, lectureDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /lectures} : get all the lectures.
     *
     * @param pageable the pagination information.
     * @param videoId optional video id to filter by.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of lectures in body.
     */
    @GetMapping("")
    public ResponseEntity<List<LectureDTO>> getAllLectures(
        @org.springdoc.core.annotations.ParameterObject Pageable pageable,
        @RequestParam(value = "video.id", required = false) Long videoId
    ) {
        LOG.debug("REST request to get a page of Lectures, videoId: {}", videoId);
        Page<LectureDTO> page;
        if (videoId != null) {
            page = lectureService.findByVideoId(videoId, pageable);
        } else {
            page = lectureService.findAll(pageable);
        }
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /lectures/:id} : get the "id" lecture.
     *
     * @param id the id of the lectureDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the lectureDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<LectureDTO> getLecture(@PathVariable("id") Long id) {
        LOG.debug("REST request to get Lecture : {}", id);
        Optional<LectureDTO> lectureDTO = lectureService.findOne(id);
        return ResponseUtil.wrapOrNotFound(lectureDTO);
    }

    /**
     * {@code DELETE  /lectures/:id} : delete the "id" lecture.
     *
     * @param id the id of the lectureDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLecture(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete Lecture : {}", id);
        lectureService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }

    /**
     * {@code SEARCH  /lectures/_search?query=:query} : search for the lecture corresponding
     * to the query.
     *
     * @param query the query of the lecture search.
     * @param pageable the pagination information.
     * @return the result of the search.
     */
    @GetMapping("/_search")
    public ResponseEntity<List<LectureDTO>> searchLectures(
        @RequestParam("query") String query,
        @org.springdoc.core.annotations.ParameterObject Pageable pageable
    ) {
        LOG.debug("REST request to search for a page of Lectures for query {}", query);
        try {
            Page<LectureDTO> page = lectureService.search(query, pageable);
            HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
            return ResponseEntity.ok().headers(headers).body(page.getContent());
        } catch (RuntimeException e) {
            throw ElasticsearchExceptionMapper.mapException(e);
        }
    }
}
