package com.mycompany.myapp.web.rest;

import static com.mycompany.myapp.domain.VideoQAAsserts.*;
import static com.mycompany.myapp.web.rest.TestUtil.createUpdateProxyForBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mycompany.myapp.IntegrationTest;
import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.domain.VideoQA;
import com.mycompany.myapp.repository.VideoQARepository;
import com.mycompany.myapp.repository.search.VideoQASearchRepository;
import com.mycompany.myapp.service.dto.VideoQADTO;
import com.mycompany.myapp.service.mapper.VideoQAMapper;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.assertj.core.util.IterableUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.util.Streamable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration tests for the {@link VideoQAResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class VideoQAResourceIT {

    private static final String DEFAULT_USER_QUESTION = "AAAAAAAAAA";
    private static final String UPDATED_USER_QUESTION = "BBBBBBBBBB";

    private static final String DEFAULT_AI_ANSWER = "AAAAAAAAAA";
    private static final String UPDATED_AI_ANSWER = "BBBBBBBBBB";

    private static final String ENTITY_API_URL = "/api/video-qas";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";
    private static final String ENTITY_SEARCH_API_URL = "/api/video-qas/_search";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private VideoQARepository videoQARepository;

    @Autowired
    private VideoQAMapper videoQAMapper;

    @Autowired
    private VideoQASearchRepository videoQASearchRepository;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restVideoQAMockMvc;

    private VideoQA videoQA;

    private VideoQA insertedVideoQA;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static VideoQA createEntity(EntityManager em) {
        VideoQA videoQA = new VideoQA().userQuestion(DEFAULT_USER_QUESTION).aiAnswer(DEFAULT_AI_ANSWER);
        // Add required entity
        Video video;
        if (TestUtil.findAll(em, Video.class).isEmpty()) {
            video = VideoResourceIT.createEntity();
            em.persist(video);
            em.flush();
        } else {
            video = TestUtil.findAll(em, Video.class).get(0);
        }
        videoQA.setVideo(video);
        return videoQA;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static VideoQA createUpdatedEntity(EntityManager em) {
        VideoQA updatedVideoQA = new VideoQA().userQuestion(UPDATED_USER_QUESTION).aiAnswer(UPDATED_AI_ANSWER);
        // Add required entity
        Video video;
        if (TestUtil.findAll(em, Video.class).isEmpty()) {
            video = VideoResourceIT.createUpdatedEntity();
            em.persist(video);
            em.flush();
        } else {
            video = TestUtil.findAll(em, Video.class).get(0);
        }
        updatedVideoQA.setVideo(video);
        return updatedVideoQA;
    }

    @BeforeEach
    void initTest() {
        videoQA = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedVideoQA != null) {
            videoQARepository.delete(insertedVideoQA);
            videoQASearchRepository.delete(insertedVideoQA);
            insertedVideoQA = null;
        }
    }

    @Test
    @Transactional
    void createVideoQA() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        // Create the VideoQA
        VideoQADTO videoQADTO = videoQAMapper.toDto(videoQA);
        var returnedVideoQADTO = om.readValue(
            restVideoQAMockMvc
                .perform(
                    post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(videoQADTO))
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            VideoQADTO.class
        );

        // Validate the VideoQA in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedVideoQA = videoQAMapper.toEntity(returnedVideoQADTO);
        assertVideoQAUpdatableFieldsEquals(returnedVideoQA, getPersistedVideoQA(returnedVideoQA));

        await()
            .atMost(5, TimeUnit.SECONDS)
            .untilAsserted(() -> {
                int searchDatabaseSizeAfter = IterableUtil.sizeOf(videoQASearchRepository.findAll());
                assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore + 1);
            });

        insertedVideoQA = returnedVideoQA;
    }

    @Test
    @Transactional
    void createVideoQAWithExistingId() throws Exception {
        // Create the VideoQA with an existing ID
        videoQA.setId(1L);
        VideoQADTO videoQADTO = videoQAMapper.toDto(videoQA);

        long databaseSizeBeforeCreate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(videoQASearchRepository.findAll());

        // An entity with an existing ID cannot be created, so this API call must fail
        restVideoQAMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(videoQADTO)))
            .andExpect(status().isBadRequest());

        // Validate the VideoQA in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void getAllVideoQAS() throws Exception {
        // Initialize the database
        insertedVideoQA = videoQARepository.saveAndFlush(videoQA);

        // Get all the videoQAList
        restVideoQAMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(videoQA.getId().intValue())))
            .andExpect(jsonPath("$.[*].userQuestion").value(hasItem(DEFAULT_USER_QUESTION)))
            .andExpect(jsonPath("$.[*].aiAnswer").value(hasItem(DEFAULT_AI_ANSWER)));
    }

    @Test
    @Transactional
    void getVideoQA() throws Exception {
        // Initialize the database
        insertedVideoQA = videoQARepository.saveAndFlush(videoQA);

        // Get the videoQA
        restVideoQAMockMvc
            .perform(get(ENTITY_API_URL_ID, videoQA.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(videoQA.getId().intValue()))
            .andExpect(jsonPath("$.userQuestion").value(DEFAULT_USER_QUESTION))
            .andExpect(jsonPath("$.aiAnswer").value(DEFAULT_AI_ANSWER));
    }

    @Test
    @Transactional
    void getNonExistingVideoQA() throws Exception {
        // Get the videoQA
        restVideoQAMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingVideoQA() throws Exception {
        // Initialize the database
        insertedVideoQA = videoQARepository.saveAndFlush(videoQA);

        long databaseSizeBeforeUpdate = getRepositoryCount();
        videoQASearchRepository.save(videoQA);
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(videoQASearchRepository.findAll());

        // Update the videoQA
        VideoQA updatedVideoQA = videoQARepository.findById(videoQA.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedVideoQA are not directly saved in db
        em.detach(updatedVideoQA);
        updatedVideoQA.userQuestion(UPDATED_USER_QUESTION).aiAnswer(UPDATED_AI_ANSWER);
        VideoQADTO videoQADTO = videoQAMapper.toDto(updatedVideoQA);

        restVideoQAMockMvc
            .perform(
                put(ENTITY_API_URL_ID, videoQADTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(videoQADTO))
            )
            .andExpect(status().isOk());

        // Validate the VideoQA in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedVideoQAToMatchAllProperties(updatedVideoQA);

        await()
            .atMost(5, TimeUnit.SECONDS)
            .untilAsserted(() -> {
                int searchDatabaseSizeAfter = IterableUtil.sizeOf(videoQASearchRepository.findAll());
                assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
                List<VideoQA> videoQASearchList = Streamable.of(videoQASearchRepository.findAll()).toList();
                VideoQA testVideoQASearch = videoQASearchList.get(searchDatabaseSizeAfter - 1);

                assertVideoQAAllPropertiesEquals(testVideoQASearch, updatedVideoQA);
            });
    }

    @Test
    @Transactional
    void putNonExistingVideoQA() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        videoQA.setId(longCount.incrementAndGet());

        // Create the VideoQA
        VideoQADTO videoQADTO = videoQAMapper.toDto(videoQA);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restVideoQAMockMvc
            .perform(
                put(ENTITY_API_URL_ID, videoQADTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(videoQADTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the VideoQA in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void putWithIdMismatchVideoQA() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        videoQA.setId(longCount.incrementAndGet());

        // Create the VideoQA
        VideoQADTO videoQADTO = videoQAMapper.toDto(videoQA);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restVideoQAMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(videoQADTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the VideoQA in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamVideoQA() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        videoQA.setId(longCount.incrementAndGet());

        // Create the VideoQA
        VideoQADTO videoQADTO = videoQAMapper.toDto(videoQA);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restVideoQAMockMvc
            .perform(put(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(videoQADTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the VideoQA in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void partialUpdateVideoQAWithPatch() throws Exception {
        // Initialize the database
        insertedVideoQA = videoQARepository.saveAndFlush(videoQA);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the videoQA using partial update
        VideoQA partialUpdatedVideoQA = new VideoQA();
        partialUpdatedVideoQA.setId(videoQA.getId());

        partialUpdatedVideoQA.userQuestion(UPDATED_USER_QUESTION).aiAnswer(UPDATED_AI_ANSWER);

        restVideoQAMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedVideoQA.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedVideoQA))
            )
            .andExpect(status().isOk());

        // Validate the VideoQA in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertVideoQAUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedVideoQA, videoQA), getPersistedVideoQA(videoQA));
    }

    @Test
    @Transactional
    void fullUpdateVideoQAWithPatch() throws Exception {
        // Initialize the database
        insertedVideoQA = videoQARepository.saveAndFlush(videoQA);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the videoQA using partial update
        VideoQA partialUpdatedVideoQA = new VideoQA();
        partialUpdatedVideoQA.setId(videoQA.getId());

        partialUpdatedVideoQA.userQuestion(UPDATED_USER_QUESTION).aiAnswer(UPDATED_AI_ANSWER);

        restVideoQAMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedVideoQA.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedVideoQA))
            )
            .andExpect(status().isOk());

        // Validate the VideoQA in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertVideoQAUpdatableFieldsEquals(partialUpdatedVideoQA, getPersistedVideoQA(partialUpdatedVideoQA));
    }

    @Test
    @Transactional
    void patchNonExistingVideoQA() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        videoQA.setId(longCount.incrementAndGet());

        // Create the VideoQA
        VideoQADTO videoQADTO = videoQAMapper.toDto(videoQA);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restVideoQAMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, videoQADTO.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(videoQADTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the VideoQA in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void patchWithIdMismatchVideoQA() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        videoQA.setId(longCount.incrementAndGet());

        // Create the VideoQA
        VideoQADTO videoQADTO = videoQAMapper.toDto(videoQA);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restVideoQAMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(videoQADTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the VideoQA in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamVideoQA() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        videoQA.setId(longCount.incrementAndGet());

        // Create the VideoQA
        VideoQADTO videoQADTO = videoQAMapper.toDto(videoQA);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restVideoQAMockMvc
            .perform(
                patch(ENTITY_API_URL).with(csrf()).contentType("application/merge-patch+json").content(om.writeValueAsBytes(videoQADTO))
            )
            .andExpect(status().isMethodNotAllowed());

        // Validate the VideoQA in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void deleteVideoQA() throws Exception {
        // Initialize the database
        insertedVideoQA = videoQARepository.saveAndFlush(videoQA);
        videoQARepository.save(videoQA);
        videoQASearchRepository.save(videoQA);

        long databaseSizeBeforeDelete = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        assertThat(searchDatabaseSizeBefore).isEqualTo(databaseSizeBeforeDelete);

        // Delete the videoQA
        restVideoQAMockMvc
            .perform(delete(ENTITY_API_URL_ID, videoQA.getId()).with(csrf()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(videoQASearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore - 1);
    }

    @Test
    @Transactional
    void searchVideoQA() throws Exception {
        // Initialize the database
        insertedVideoQA = videoQARepository.saveAndFlush(videoQA);
        videoQASearchRepository.save(videoQA);

        // Search the videoQA
        restVideoQAMockMvc
            .perform(get(ENTITY_SEARCH_API_URL + "?query=id:" + videoQA.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(videoQA.getId().intValue())))
            .andExpect(jsonPath("$.[*].userQuestion").value(hasItem(DEFAULT_USER_QUESTION.toString())))
            .andExpect(jsonPath("$.[*].aiAnswer").value(hasItem(DEFAULT_AI_ANSWER.toString())));
    }

    protected long getRepositoryCount() {
        return videoQARepository.count();
    }

    protected void assertIncrementedRepositoryCount(long countBefore) {
        assertThat(countBefore + 1).isEqualTo(getRepositoryCount());
    }

    protected void assertDecrementedRepositoryCount(long countBefore) {
        assertThat(countBefore - 1).isEqualTo(getRepositoryCount());
    }

    protected void assertSameRepositoryCount(long countBefore) {
        assertThat(countBefore).isEqualTo(getRepositoryCount());
    }

    protected VideoQA getPersistedVideoQA(VideoQA videoQA) {
        return videoQARepository.findById(videoQA.getId()).orElseThrow();
    }

    protected void assertPersistedVideoQAToMatchAllProperties(VideoQA expectedVideoQA) {
        assertVideoQAAllPropertiesEquals(expectedVideoQA, getPersistedVideoQA(expectedVideoQA));
    }

    protected void assertPersistedVideoQAToMatchUpdatableProperties(VideoQA expectedVideoQA) {
        assertVideoQAAllUpdatablePropertiesEquals(expectedVideoQA, getPersistedVideoQA(expectedVideoQA));
    }
}
