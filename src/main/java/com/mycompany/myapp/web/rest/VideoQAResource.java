package com.mycompany.myapp.web.rest;

import com.mycompany.myapp.repository.VideoQARepository;
import com.mycompany.myapp.service.VideoQAService;
import com.mycompany.myapp.service.dto.AskQuestionRequest;
import com.mycompany.myapp.service.dto.VideoQADTO;
import com.mycompany.myapp.web.rest.errors.BadRequestAlertException;
import com.mycompany.myapp.web.rest.errors.ElasticsearchExceptionMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link com.mycompany.myapp.domain.VideoQA}.
 */
@RestController
@RequestMapping("/api/video-qas")
public class VideoQAResource {

    private static final Logger LOG = LoggerFactory.getLogger(VideoQAResource.class);

    private static final String ENTITY_NAME = "assistantWithVideoVideoQa";

    @Value("${jhipster.clientApp.name}")
    private String applicationName;

    private final VideoQAService videoQAService;

    private final VideoQARepository videoQARepository;

    public VideoQAResource(VideoQAService videoQAService, VideoQARepository videoQARepository) {
        this.videoQAService = videoQAService;
        this.videoQARepository = videoQARepository;
    }

    /**
     * {@code POST  /video-qas/ask} : 用户针对视频提问，AI 回答并保存
     *
     * @param request 包含 videoId 和 userQuestion
     * @return 保存后的 VideoQADTO（包含 AI 回答）
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("/ask")
    public ResponseEntity<VideoQADTO> askQuestion(@Valid @RequestBody AskQuestionRequest request) throws URISyntaxException {
        LOG.debug("REST request to ask question: {}", request);

        VideoQADTO result = videoQAService.askQuestion(request);

        return ResponseEntity.created(new URI("/api/video-qas/" + result.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, result.getId().toString()))
            .body(result);
    }

    /**
     * {@code POST /video-qas/images/upload} : 上传问答图片到 R2，并返回可访问 URL
     */
    @PostMapping(value = "/images/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> uploadQuestionImage(
        @RequestParam("videoId") Long videoId,
        @RequestParam("file") MultipartFile file
    ) {
        LOG.debug("REST request to upload question image, videoId={}, file={}", videoId, file != null ? file.getOriginalFilename() : null);
        String currentUser = com.mycompany.myapp.security.SecurityUtils.getCurrentUserLogin()
            .orElseThrow(() -> new BadRequestAlertException("User not logged in", ENTITY_NAME, "notloggedin"));

        try {
            String imageUrl = videoQAService.uploadQuestionImage(videoId, file, currentUser);
            Map<String, String> payload = new HashMap<>();
            payload.put("imageUrl", imageUrl);
            return ResponseEntity.ok(payload);
        } catch (Exception e) {
            LOG.error("Failed to upload QA image, videoId={}", videoId, e);
            throw new BadRequestAlertException("Failed to upload image: " + e.getMessage(), ENTITY_NAME, "imageuploadfailed");
        }
    }

    /**
     * {@code POST  /video-qas} : Create a new videoQA.
     *
     * @param videoQADTO the videoQADTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new videoQADTO, or with status {@code 400 (Bad Request)} if the videoQA has already an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<VideoQADTO> createVideoQA(@Valid @RequestBody VideoQADTO videoQADTO) throws URISyntaxException {
        LOG.debug("REST request to save VideoQA : {}", videoQADTO);
        if (videoQADTO.getId() != null) {
            throw new BadRequestAlertException("A new videoQA cannot already have an ID", ENTITY_NAME, "idexists");
        }
        videoQADTO = videoQAService.save(videoQADTO);
        return ResponseEntity.created(new URI("/api/video-qas/" + videoQADTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, videoQADTO.getId().toString()))
            .body(videoQADTO);
    }

    /**
     * {@code PUT  /video-qas/:id} : Updates an existing videoQA.
     *
     * @param id the id of the videoQADTO to save.
     * @param videoQADTO the videoQADTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated videoQADTO,
     * or with status {@code 400 (Bad Request)} if the videoQADTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the videoQADTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<VideoQADTO> updateVideoQA(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody VideoQADTO videoQADTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update VideoQA : {}, {}", id, videoQADTO);
        if (videoQADTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, videoQADTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!videoQARepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        videoQADTO = videoQAService.update(videoQADTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, videoQADTO.getId().toString()))
            .body(videoQADTO);
    }

    /**
     * {@code PATCH  /video-qas/:id} : Partial updates given fields of an existing videoQA, field will ignore if it is null
     *
     * @param id the id of the videoQADTO to save.
     * @param videoQADTO the videoQADTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated videoQADTO,
     * or with status {@code 400 (Bad Request)} if the videoQADTO is not valid,
     * or with status {@code 404 (Not Found)} if the videoQADTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the videoQADTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<VideoQADTO> partialUpdateVideoQA(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody VideoQADTO videoQADTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partial update VideoQA partially : {}, {}", id, videoQADTO);
        if (videoQADTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, videoQADTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!videoQARepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<VideoQADTO> result = videoQAService.partialUpdate(videoQADTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, videoQADTO.getId().toString())
        );
    }

    /**
     * {@code GET  /video-qas} : get all the videoQAS.
     *
     * @param pageable the pagination information.
     * @param videoId optional video id to filter by.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of videoQAS in body.
     */
    @GetMapping("")
    public ResponseEntity<List<VideoQADTO>> getAllVideoQAS(
        @org.springdoc.core.annotations.ParameterObject Pageable pageable,
        @RequestParam(value = "video.id", required = false) Long videoId
    ) {
        LOG.debug("REST request to get a page of VideoQAS, videoId: {}", videoId);
        Page<VideoQADTO> page;
        if (videoId != null) {
            page = videoQAService.findByVideoId(videoId, pageable);
        } else {
            page = videoQAService.findAll(pageable);
        }
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /video-qas/:id} : get the "id" videoQA.
     *
     * @param id the id of the videoQADTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the videoQADTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<VideoQADTO> getVideoQA(@PathVariable("id") Long id) {
        LOG.debug("REST request to get VideoQA : {}", id);
        Optional<VideoQADTO> videoQADTO = videoQAService.findOne(id);
        return ResponseUtil.wrapOrNotFound(videoQADTO);
    }

    /**
     * {@code DELETE  /video-qas/:id} : delete the "id" videoQA.
     *
     * @param id the id of the videoQADTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVideoQA(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete VideoQA : {}", id);
        videoQAService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }

    /**
     * {@code SEARCH  /video-qas/_search?query=:query} : search for the videoQA corresponding
     * to the query.
     *
     * @param query the query of the videoQA search.
     * @param pageable the pagination information.
     * @return the result of the search.
     */
    @GetMapping("/_search")
    public ResponseEntity<List<VideoQADTO>> searchVideoQAS(
        @RequestParam("query") String query,
        @org.springdoc.core.annotations.ParameterObject Pageable pageable
    ) {
        LOG.debug("REST request to search for a page of VideoQAS for query {}", query);
        try {
            Page<VideoQADTO> page = videoQAService.search(query, pageable);
            HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
            return ResponseEntity.ok().headers(headers).body(page.getContent());
        } catch (RuntimeException e) {
            throw ElasticsearchExceptionMapper.mapException(e);
        }
    }
}
