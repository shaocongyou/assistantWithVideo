package com.mycompany.myapp.web.rest;

import static com.mycompany.myapp.domain.SubtitleAsserts.*;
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
import com.mycompany.myapp.domain.Subtitle;
import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.repository.SubtitleRepository;
import com.mycompany.myapp.repository.search.SubtitleSearchRepository;
import com.mycompany.myapp.service.dto.SubtitleDTO;
import com.mycompany.myapp.service.mapper.SubtitleMapper;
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
 * Integration tests for the {@link SubtitleResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class SubtitleResourceIT {

    private static final String DEFAULT_CONTENT = "AAAAAAAAAA";
    private static final String UPDATED_CONTENT = "BBBBBBBBBB";

    private static final String ENTITY_API_URL = "/api/subtitles";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";
    private static final String ENTITY_SEARCH_API_URL = "/api/subtitles/_search";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private SubtitleRepository subtitleRepository;

    @Autowired
    private SubtitleMapper subtitleMapper;

    @Autowired
    private SubtitleSearchRepository subtitleSearchRepository;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restSubtitleMockMvc;

    private Subtitle subtitle;

    private Subtitle insertedSubtitle;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Subtitle createEntity(EntityManager em) {
        Subtitle subtitle = new Subtitle().content(DEFAULT_CONTENT);
        // Add required entity
        Video video;
        if (TestUtil.findAll(em, Video.class).isEmpty()) {
            video = VideoResourceIT.createEntity();
            em.persist(video);
            em.flush();
        } else {
            video = TestUtil.findAll(em, Video.class).get(0);
        }
        subtitle.setVideo(video);
        return subtitle;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Subtitle createUpdatedEntity(EntityManager em) {
        Subtitle updatedSubtitle = new Subtitle().content(UPDATED_CONTENT);
        // Add required entity
        Video video;
        if (TestUtil.findAll(em, Video.class).isEmpty()) {
            video = VideoResourceIT.createUpdatedEntity();
            em.persist(video);
            em.flush();
        } else {
            video = TestUtil.findAll(em, Video.class).get(0);
        }
        updatedSubtitle.setVideo(video);
        return updatedSubtitle;
    }

    @BeforeEach
    void initTest() {
        subtitle = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedSubtitle != null) {
            subtitleRepository.delete(insertedSubtitle);
            subtitleSearchRepository.delete(insertedSubtitle);
            insertedSubtitle = null;
        }
    }

    @Test
    @Transactional
    void createSubtitle() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        // Create the Subtitle
        SubtitleDTO subtitleDTO = subtitleMapper.toDto(subtitle);
        var returnedSubtitleDTO = om.readValue(
            restSubtitleMockMvc
                .perform(
                    post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(subtitleDTO))
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            SubtitleDTO.class
        );

        // Validate the Subtitle in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedSubtitle = subtitleMapper.toEntity(returnedSubtitleDTO);
        assertSubtitleUpdatableFieldsEquals(returnedSubtitle, getPersistedSubtitle(returnedSubtitle));

        await()
            .atMost(5, TimeUnit.SECONDS)
            .untilAsserted(() -> {
                int searchDatabaseSizeAfter = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
                assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore + 1);
            });

        insertedSubtitle = returnedSubtitle;
    }

    @Test
    @Transactional
    void createSubtitleWithExistingId() throws Exception {
        // Create the Subtitle with an existing ID
        subtitle.setId(1L);
        SubtitleDTO subtitleDTO = subtitleMapper.toDto(subtitle);

        long databaseSizeBeforeCreate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(subtitleSearchRepository.findAll());

        // An entity with an existing ID cannot be created, so this API call must fail
        restSubtitleMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(subtitleDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Subtitle in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void getAllSubtitles() throws Exception {
        // Initialize the database
        insertedSubtitle = subtitleRepository.saveAndFlush(subtitle);

        // Get all the subtitleList
        restSubtitleMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(subtitle.getId().intValue())))
            .andExpect(jsonPath("$.[*].content").value(hasItem(DEFAULT_CONTENT)));
    }

    @Test
    @Transactional
    void getSubtitle() throws Exception {
        // Initialize the database
        insertedSubtitle = subtitleRepository.saveAndFlush(subtitle);

        // Get the subtitle
        restSubtitleMockMvc
            .perform(get(ENTITY_API_URL_ID, subtitle.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(subtitle.getId().intValue()))
            .andExpect(jsonPath("$.content").value(DEFAULT_CONTENT));
    }

    @Test
    @Transactional
    void getNonExistingSubtitle() throws Exception {
        // Get the subtitle
        restSubtitleMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingSubtitle() throws Exception {
        // Initialize the database
        insertedSubtitle = subtitleRepository.saveAndFlush(subtitle);

        long databaseSizeBeforeUpdate = getRepositoryCount();
        subtitleSearchRepository.save(subtitle);
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(subtitleSearchRepository.findAll());

        // Update the subtitle
        Subtitle updatedSubtitle = subtitleRepository.findById(subtitle.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedSubtitle are not directly saved in db
        em.detach(updatedSubtitle);
        updatedSubtitle.content(UPDATED_CONTENT);
        SubtitleDTO subtitleDTO = subtitleMapper.toDto(updatedSubtitle);

        restSubtitleMockMvc
            .perform(
                put(ENTITY_API_URL_ID, subtitleDTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(subtitleDTO))
            )
            .andExpect(status().isOk());

        // Validate the Subtitle in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedSubtitleToMatchAllProperties(updatedSubtitle);

        await()
            .atMost(5, TimeUnit.SECONDS)
            .untilAsserted(() -> {
                int searchDatabaseSizeAfter = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
                assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
                List<Subtitle> subtitleSearchList = Streamable.of(subtitleSearchRepository.findAll()).toList();
                Subtitle testSubtitleSearch = subtitleSearchList.get(searchDatabaseSizeAfter - 1);

                assertSubtitleAllPropertiesEquals(testSubtitleSearch, updatedSubtitle);
            });
    }

    @Test
    @Transactional
    void putNonExistingSubtitle() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        subtitle.setId(longCount.incrementAndGet());

        // Create the Subtitle
        SubtitleDTO subtitleDTO = subtitleMapper.toDto(subtitle);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restSubtitleMockMvc
            .perform(
                put(ENTITY_API_URL_ID, subtitleDTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(subtitleDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Subtitle in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void putWithIdMismatchSubtitle() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        subtitle.setId(longCount.incrementAndGet());

        // Create the Subtitle
        SubtitleDTO subtitleDTO = subtitleMapper.toDto(subtitle);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSubtitleMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(subtitleDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Subtitle in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamSubtitle() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        subtitle.setId(longCount.incrementAndGet());

        // Create the Subtitle
        SubtitleDTO subtitleDTO = subtitleMapper.toDto(subtitle);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSubtitleMockMvc
            .perform(put(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(subtitleDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Subtitle in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void partialUpdateSubtitleWithPatch() throws Exception {
        // Initialize the database
        insertedSubtitle = subtitleRepository.saveAndFlush(subtitle);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the subtitle using partial update
        Subtitle partialUpdatedSubtitle = new Subtitle();
        partialUpdatedSubtitle.setId(subtitle.getId());

        restSubtitleMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedSubtitle.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedSubtitle))
            )
            .andExpect(status().isOk());

        // Validate the Subtitle in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertSubtitleUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedSubtitle, subtitle), getPersistedSubtitle(subtitle));
    }

    @Test
    @Transactional
    void fullUpdateSubtitleWithPatch() throws Exception {
        // Initialize the database
        insertedSubtitle = subtitleRepository.saveAndFlush(subtitle);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the subtitle using partial update
        Subtitle partialUpdatedSubtitle = new Subtitle();
        partialUpdatedSubtitle.setId(subtitle.getId());

        partialUpdatedSubtitle.content(UPDATED_CONTENT);

        restSubtitleMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedSubtitle.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedSubtitle))
            )
            .andExpect(status().isOk());

        // Validate the Subtitle in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertSubtitleUpdatableFieldsEquals(partialUpdatedSubtitle, getPersistedSubtitle(partialUpdatedSubtitle));
    }

    @Test
    @Transactional
    void patchNonExistingSubtitle() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        subtitle.setId(longCount.incrementAndGet());

        // Create the Subtitle
        SubtitleDTO subtitleDTO = subtitleMapper.toDto(subtitle);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restSubtitleMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, subtitleDTO.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(subtitleDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Subtitle in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void patchWithIdMismatchSubtitle() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        subtitle.setId(longCount.incrementAndGet());

        // Create the Subtitle
        SubtitleDTO subtitleDTO = subtitleMapper.toDto(subtitle);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSubtitleMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(subtitleDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Subtitle in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamSubtitle() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        subtitle.setId(longCount.incrementAndGet());

        // Create the Subtitle
        SubtitleDTO subtitleDTO = subtitleMapper.toDto(subtitle);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restSubtitleMockMvc
            .perform(
                patch(ENTITY_API_URL).with(csrf()).contentType("application/merge-patch+json").content(om.writeValueAsBytes(subtitleDTO))
            )
            .andExpect(status().isMethodNotAllowed());

        // Validate the Subtitle in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void deleteSubtitle() throws Exception {
        // Initialize the database
        insertedSubtitle = subtitleRepository.saveAndFlush(subtitle);
        subtitleRepository.save(subtitle);
        subtitleSearchRepository.save(subtitle);

        long databaseSizeBeforeDelete = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        assertThat(searchDatabaseSizeBefore).isEqualTo(databaseSizeBeforeDelete);

        // Delete the subtitle
        restSubtitleMockMvc
            .perform(delete(ENTITY_API_URL_ID, subtitle.getId()).with(csrf()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(subtitleSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore - 1);
    }

    @Test
    @Transactional
    void searchSubtitle() throws Exception {
        // Initialize the database
        insertedSubtitle = subtitleRepository.saveAndFlush(subtitle);
        subtitleSearchRepository.save(subtitle);

        // Search the subtitle
        restSubtitleMockMvc
            .perform(get(ENTITY_SEARCH_API_URL + "?query=id:" + subtitle.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(subtitle.getId().intValue())))
            .andExpect(jsonPath("$.[*].content").value(hasItem(DEFAULT_CONTENT.toString())));
    }

    protected long getRepositoryCount() {
        return subtitleRepository.count();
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

    protected Subtitle getPersistedSubtitle(Subtitle subtitle) {
        return subtitleRepository.findById(subtitle.getId()).orElseThrow();
    }

    protected void assertPersistedSubtitleToMatchAllProperties(Subtitle expectedSubtitle) {
        assertSubtitleAllPropertiesEquals(expectedSubtitle, getPersistedSubtitle(expectedSubtitle));
    }

    protected void assertPersistedSubtitleToMatchUpdatableProperties(Subtitle expectedSubtitle) {
        assertSubtitleAllUpdatablePropertiesEquals(expectedSubtitle, getPersistedSubtitle(expectedSubtitle));
    }
}
