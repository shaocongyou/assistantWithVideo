package com.mycompany.myapp.web.rest;

import static com.mycompany.myapp.domain.LectureAsserts.*;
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
import com.mycompany.myapp.domain.Lecture;
import com.mycompany.myapp.domain.Video;
import com.mycompany.myapp.domain.enumeration.LectureSourceType;
import com.mycompany.myapp.repository.LectureRepository;
import com.mycompany.myapp.repository.search.LectureSearchRepository;
import com.mycompany.myapp.service.dto.LectureDTO;
import com.mycompany.myapp.service.mapper.LectureMapper;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
 * Integration tests for the {@link LectureResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class LectureResourceIT {

    private static final Integer DEFAULT_VERSION = 1;
    private static final Integer UPDATED_VERSION = 2;

    private static final String DEFAULT_CONTENT = "AAAAAAAAAA";
    private static final String UPDATED_CONTENT = "BBBBBBBBBB";

    private static final String DEFAULT_SUMMARY = "AAAAAAAAAA";
    private static final String UPDATED_SUMMARY = "BBBBBBBBBB";

    private static final LectureSourceType DEFAULT_SOURCE_TYPE = LectureSourceType.SUBTITLE;
    private static final LectureSourceType UPDATED_SOURCE_TYPE = LectureSourceType.QA_UPDATE;

    private static final String DEFAULT_RELATED_QA_IDS = "AAAAAAAAAA";
    private static final String UPDATED_RELATED_QA_IDS = "BBBBBBBBBB";

    private static final Instant DEFAULT_CREATED_AT = Instant.ofEpochMilli(0L);
    private static final Instant UPDATED_CREATED_AT = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    private static final Boolean DEFAULT_IS_LATEST = false;
    private static final Boolean UPDATED_IS_LATEST = true;

    private static final String ENTITY_API_URL = "/api/lectures";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";
    private static final String ENTITY_SEARCH_API_URL = "/api/lectures/_search";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private LectureRepository lectureRepository;

    @Autowired
    private LectureMapper lectureMapper;

    @Autowired
    private LectureSearchRepository lectureSearchRepository;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restLectureMockMvc;

    private Lecture lecture;

    private Lecture insertedLecture;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Lecture createEntity(EntityManager em) {
        Lecture lecture = new Lecture()
            .version(DEFAULT_VERSION)
            .content(DEFAULT_CONTENT)
            .summary(DEFAULT_SUMMARY)
            .sourceType(DEFAULT_SOURCE_TYPE)
            .relatedQaIds(DEFAULT_RELATED_QA_IDS)
            .createdAt(DEFAULT_CREATED_AT)
            .isLatest(DEFAULT_IS_LATEST);
        // Add required entity
        Video video;
        if (TestUtil.findAll(em, Video.class).isEmpty()) {
            video = VideoResourceIT.createEntity();
            em.persist(video);
            em.flush();
        } else {
            video = TestUtil.findAll(em, Video.class).get(0);
        }
        lecture.setVideo(video);
        return lecture;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static Lecture createUpdatedEntity(EntityManager em) {
        Lecture updatedLecture = new Lecture()
            .version(UPDATED_VERSION)
            .content(UPDATED_CONTENT)
            .summary(UPDATED_SUMMARY)
            .sourceType(UPDATED_SOURCE_TYPE)
            .relatedQaIds(UPDATED_RELATED_QA_IDS)
            .createdAt(UPDATED_CREATED_AT)
            .isLatest(UPDATED_IS_LATEST);
        // Add required entity
        Video video;
        if (TestUtil.findAll(em, Video.class).isEmpty()) {
            video = VideoResourceIT.createUpdatedEntity();
            em.persist(video);
            em.flush();
        } else {
            video = TestUtil.findAll(em, Video.class).get(0);
        }
        updatedLecture.setVideo(video);
        return updatedLecture;
    }

    @BeforeEach
    void initTest() {
        lecture = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedLecture != null) {
            lectureRepository.delete(insertedLecture);
            lectureSearchRepository.delete(insertedLecture);
            insertedLecture = null;
        }
    }

    @Test
    @Transactional
    void createLecture() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        // Create the Lecture
        LectureDTO lectureDTO = lectureMapper.toDto(lecture);
        var returnedLectureDTO = om.readValue(
            restLectureMockMvc
                .perform(
                    post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(lectureDTO))
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            LectureDTO.class
        );

        // Validate the Lecture in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedLecture = lectureMapper.toEntity(returnedLectureDTO);
        assertLectureUpdatableFieldsEquals(returnedLecture, getPersistedLecture(returnedLecture));

        await()
            .atMost(5, TimeUnit.SECONDS)
            .untilAsserted(() -> {
                int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
                assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore + 1);
            });

        insertedLecture = returnedLecture;
    }

    @Test
    @Transactional
    void createLectureWithExistingId() throws Exception {
        // Create the Lecture with an existing ID
        lecture.setId(1L);
        LectureDTO lectureDTO = lectureMapper.toDto(lecture);

        long databaseSizeBeforeCreate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());

        // An entity with an existing ID cannot be created, so this API call must fail
        restLectureMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(lectureDTO)))
            .andExpect(status().isBadRequest());

        // Validate the Lecture in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void checkVersionIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        // set the field null
        lecture.setVersion(null);

        // Create the Lecture, which fails.
        LectureDTO lectureDTO = lectureMapper.toDto(lecture);

        restLectureMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(lectureDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);

        int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void checkCreatedAtIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        // set the field null
        lecture.setCreatedAt(null);

        // Create the Lecture, which fails.
        LectureDTO lectureDTO = lectureMapper.toDto(lecture);

        restLectureMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(lectureDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);

        int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void getAllLectures() throws Exception {
        // Initialize the database
        insertedLecture = lectureRepository.saveAndFlush(lecture);

        // Get all the lectureList
        restLectureMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(lecture.getId().intValue())))
            .andExpect(jsonPath("$.[*].version").value(hasItem(DEFAULT_VERSION)))
            .andExpect(jsonPath("$.[*].content").value(hasItem(DEFAULT_CONTENT)))
            .andExpect(jsonPath("$.[*].summary").value(hasItem(DEFAULT_SUMMARY)))
            .andExpect(jsonPath("$.[*].sourceType").value(hasItem(DEFAULT_SOURCE_TYPE.toString())))
            .andExpect(jsonPath("$.[*].relatedQaIds").value(hasItem(DEFAULT_RELATED_QA_IDS)))
            .andExpect(jsonPath("$.[*].createdAt").value(hasItem(DEFAULT_CREATED_AT.toString())))
            .andExpect(jsonPath("$.[*].isLatest").value(hasItem(DEFAULT_IS_LATEST)));
    }

    @Test
    @Transactional
    void getLecture() throws Exception {
        // Initialize the database
        insertedLecture = lectureRepository.saveAndFlush(lecture);

        // Get the lecture
        restLectureMockMvc
            .perform(get(ENTITY_API_URL_ID, lecture.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(lecture.getId().intValue()))
            .andExpect(jsonPath("$.version").value(DEFAULT_VERSION))
            .andExpect(jsonPath("$.content").value(DEFAULT_CONTENT))
            .andExpect(jsonPath("$.summary").value(DEFAULT_SUMMARY))
            .andExpect(jsonPath("$.sourceType").value(DEFAULT_SOURCE_TYPE.toString()))
            .andExpect(jsonPath("$.relatedQaIds").value(DEFAULT_RELATED_QA_IDS))
            .andExpect(jsonPath("$.createdAt").value(DEFAULT_CREATED_AT.toString()))
            .andExpect(jsonPath("$.isLatest").value(DEFAULT_IS_LATEST));
    }

    @Test
    @Transactional
    void getNonExistingLecture() throws Exception {
        // Get the lecture
        restLectureMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingLecture() throws Exception {
        // Initialize the database
        insertedLecture = lectureRepository.saveAndFlush(lecture);

        long databaseSizeBeforeUpdate = getRepositoryCount();
        lectureSearchRepository.save(lecture);
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());

        // Update the lecture
        Lecture updatedLecture = lectureRepository.findById(lecture.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedLecture are not directly saved in db
        em.detach(updatedLecture);
        updatedLecture
            .version(UPDATED_VERSION)
            .content(UPDATED_CONTENT)
            .summary(UPDATED_SUMMARY)
            .sourceType(UPDATED_SOURCE_TYPE)
            .relatedQaIds(UPDATED_RELATED_QA_IDS)
            .createdAt(UPDATED_CREATED_AT)
            .isLatest(UPDATED_IS_LATEST);
        LectureDTO lectureDTO = lectureMapper.toDto(updatedLecture);

        restLectureMockMvc
            .perform(
                put(ENTITY_API_URL_ID, lectureDTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(lectureDTO))
            )
            .andExpect(status().isOk());

        // Validate the Lecture in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedLectureToMatchAllProperties(updatedLecture);

        await()
            .atMost(5, TimeUnit.SECONDS)
            .untilAsserted(() -> {
                int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
                assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
                List<Lecture> lectureSearchList = Streamable.of(lectureSearchRepository.findAll()).toList();
                Lecture testLectureSearch = lectureSearchList.get(searchDatabaseSizeAfter - 1);

                assertLectureAllPropertiesEquals(testLectureSearch, updatedLecture);
            });
    }

    @Test
    @Transactional
    void putNonExistingLecture() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        lecture.setId(longCount.incrementAndGet());

        // Create the Lecture
        LectureDTO lectureDTO = lectureMapper.toDto(lecture);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restLectureMockMvc
            .perform(
                put(ENTITY_API_URL_ID, lectureDTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(lectureDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Lecture in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void putWithIdMismatchLecture() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        lecture.setId(longCount.incrementAndGet());

        // Create the Lecture
        LectureDTO lectureDTO = lectureMapper.toDto(lecture);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLectureMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(lectureDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Lecture in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamLecture() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        lecture.setId(longCount.incrementAndGet());

        // Create the Lecture
        LectureDTO lectureDTO = lectureMapper.toDto(lecture);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLectureMockMvc
            .perform(put(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(lectureDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the Lecture in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void partialUpdateLectureWithPatch() throws Exception {
        // Initialize the database
        insertedLecture = lectureRepository.saveAndFlush(lecture);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the lecture using partial update
        Lecture partialUpdatedLecture = new Lecture();
        partialUpdatedLecture.setId(lecture.getId());

        partialUpdatedLecture
            .version(UPDATED_VERSION)
            .content(UPDATED_CONTENT)
            .summary(UPDATED_SUMMARY)
            .sourceType(UPDATED_SOURCE_TYPE)
            .relatedQaIds(UPDATED_RELATED_QA_IDS)
            .createdAt(UPDATED_CREATED_AT)
            .isLatest(UPDATED_IS_LATEST);

        restLectureMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedLecture.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedLecture))
            )
            .andExpect(status().isOk());

        // Validate the Lecture in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertLectureUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedLecture, lecture), getPersistedLecture(lecture));
    }

    @Test
    @Transactional
    void fullUpdateLectureWithPatch() throws Exception {
        // Initialize the database
        insertedLecture = lectureRepository.saveAndFlush(lecture);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the lecture using partial update
        Lecture partialUpdatedLecture = new Lecture();
        partialUpdatedLecture.setId(lecture.getId());

        partialUpdatedLecture
            .version(UPDATED_VERSION)
            .content(UPDATED_CONTENT)
            .summary(UPDATED_SUMMARY)
            .sourceType(UPDATED_SOURCE_TYPE)
            .relatedQaIds(UPDATED_RELATED_QA_IDS)
            .createdAt(UPDATED_CREATED_AT)
            .isLatest(UPDATED_IS_LATEST);

        restLectureMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedLecture.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedLecture))
            )
            .andExpect(status().isOk());

        // Validate the Lecture in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertLectureUpdatableFieldsEquals(partialUpdatedLecture, getPersistedLecture(partialUpdatedLecture));
    }

    @Test
    @Transactional
    void patchNonExistingLecture() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        lecture.setId(longCount.incrementAndGet());

        // Create the Lecture
        LectureDTO lectureDTO = lectureMapper.toDto(lecture);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restLectureMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, lectureDTO.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(lectureDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Lecture in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void patchWithIdMismatchLecture() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        lecture.setId(longCount.incrementAndGet());

        // Create the Lecture
        LectureDTO lectureDTO = lectureMapper.toDto(lecture);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLectureMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(lectureDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the Lecture in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamLecture() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        lecture.setId(longCount.incrementAndGet());

        // Create the Lecture
        LectureDTO lectureDTO = lectureMapper.toDto(lecture);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restLectureMockMvc
            .perform(
                patch(ENTITY_API_URL).with(csrf()).contentType("application/merge-patch+json").content(om.writeValueAsBytes(lectureDTO))
            )
            .andExpect(status().isMethodNotAllowed());

        // Validate the Lecture in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void deleteLecture() throws Exception {
        // Initialize the database
        insertedLecture = lectureRepository.saveAndFlush(lecture);
        lectureRepository.save(lecture);
        lectureSearchRepository.save(lecture);

        long databaseSizeBeforeDelete = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        assertThat(searchDatabaseSizeBefore).isEqualTo(databaseSizeBeforeDelete);

        // Delete the lecture
        restLectureMockMvc
            .perform(delete(ENTITY_API_URL_ID, lecture.getId()).with(csrf()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(lectureSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore - 1);
    }

    @Test
    @Transactional
    void searchLecture() throws Exception {
        // Initialize the database
        insertedLecture = lectureRepository.saveAndFlush(lecture);
        lectureSearchRepository.save(lecture);

        // Search the lecture
        restLectureMockMvc
            .perform(get(ENTITY_SEARCH_API_URL + "?query=id:" + lecture.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(lecture.getId().intValue())))
            .andExpect(jsonPath("$.[*].version").value(hasItem(DEFAULT_VERSION)))
            .andExpect(jsonPath("$.[*].content").value(hasItem(DEFAULT_CONTENT.toString())))
            .andExpect(jsonPath("$.[*].summary").value(hasItem(DEFAULT_SUMMARY)))
            .andExpect(jsonPath("$.[*].sourceType").value(hasItem(DEFAULT_SOURCE_TYPE.toString())))
            .andExpect(jsonPath("$.[*].relatedQaIds").value(hasItem(DEFAULT_RELATED_QA_IDS)))
            .andExpect(jsonPath("$.[*].createdAt").value(hasItem(DEFAULT_CREATED_AT.toString())))
            .andExpect(jsonPath("$.[*].isLatest").value(hasItem(DEFAULT_IS_LATEST)));
    }

    protected long getRepositoryCount() {
        return lectureRepository.count();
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

    protected Lecture getPersistedLecture(Lecture lecture) {
        return lectureRepository.findById(lecture.getId()).orElseThrow();
    }

    protected void assertPersistedLectureToMatchAllProperties(Lecture expectedLecture) {
        assertLectureAllPropertiesEquals(expectedLecture, getPersistedLecture(expectedLecture));
    }

    protected void assertPersistedLectureToMatchUpdatableProperties(Lecture expectedLecture) {
        assertLectureAllUpdatablePropertiesEquals(expectedLecture, getPersistedLecture(expectedLecture));
    }
}
