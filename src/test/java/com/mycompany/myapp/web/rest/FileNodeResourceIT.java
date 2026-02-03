package com.mycompany.myapp.web.rest;

import static com.mycompany.myapp.domain.FileNodeAsserts.*;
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
import com.mycompany.myapp.domain.FileNode;
import com.mycompany.myapp.domain.User;
import com.mycompany.myapp.domain.enumeration.FileNodeType;
import com.mycompany.myapp.repository.FileNodeRepository;
import com.mycompany.myapp.repository.UserRepository;
import com.mycompany.myapp.repository.search.FileNodeSearchRepository;
import com.mycompany.myapp.service.dto.FileNodeDTO;
import com.mycompany.myapp.service.mapper.FileNodeMapper;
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
 * Integration tests for the {@link FileNodeResource} REST controller.
 */
@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class FileNodeResourceIT {

    private static final String DEFAULT_NAME = "AAAAAAAAAA";
    private static final String UPDATED_NAME = "BBBBBBBBBB";

    private static final FileNodeType DEFAULT_TYPE = FileNodeType.FOLDER;
    private static final FileNodeType UPDATED_TYPE = FileNodeType.FILE;

    private static final String ENTITY_API_URL = "/api/file-nodes";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";
    private static final String ENTITY_SEARCH_API_URL = "/api/file-nodes/_search";

    private static Random random = new Random();
    private static AtomicLong longCount = new AtomicLong(random.nextInt() + (2 * Integer.MAX_VALUE));

    @Autowired
    private ObjectMapper om;

    @Autowired
    private FileNodeRepository fileNodeRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileNodeMapper fileNodeMapper;

    @Autowired
    private FileNodeSearchRepository fileNodeSearchRepository;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restFileNodeMockMvc;

    private FileNode fileNode;

    private FileNode insertedFileNode;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static FileNode createEntity(EntityManager em) {
        FileNode fileNode = new FileNode().name(DEFAULT_NAME).type(DEFAULT_TYPE);
        // Add required entity
        User user = UserResourceIT.createEntity();
        em.persist(user);
        em.flush();
        fileNode.setUser(user);
        return fileNode;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static FileNode createUpdatedEntity(EntityManager em) {
        FileNode updatedFileNode = new FileNode().name(UPDATED_NAME).type(UPDATED_TYPE);
        // Add required entity
        User user = UserResourceIT.createEntity();
        em.persist(user);
        em.flush();
        updatedFileNode.setUser(user);
        return updatedFileNode;
    }

    @BeforeEach
    void initTest() {
        fileNode = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedFileNode != null) {
            fileNodeRepository.delete(insertedFileNode);
            fileNodeSearchRepository.delete(insertedFileNode);
            insertedFileNode = null;
        }
        userRepository.deleteAll();
    }

    @Test
    @Transactional
    void createFileNode() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        // Create the FileNode
        FileNodeDTO fileNodeDTO = fileNodeMapper.toDto(fileNode);
        var returnedFileNodeDTO = om.readValue(
            restFileNodeMockMvc
                .perform(
                    post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(fileNodeDTO))
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            FileNodeDTO.class
        );

        // Validate the FileNode in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedFileNode = fileNodeMapper.toEntity(returnedFileNodeDTO);
        assertFileNodeUpdatableFieldsEquals(returnedFileNode, getPersistedFileNode(returnedFileNode));

        await()
            .atMost(5, TimeUnit.SECONDS)
            .untilAsserted(() -> {
                int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
                assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore + 1);
            });

        insertedFileNode = returnedFileNode;
    }

    @Test
    @Transactional
    void createFileNodeWithExistingId() throws Exception {
        // Create the FileNode with an existing ID
        fileNode.setId(1L);
        FileNodeDTO fileNodeDTO = fileNodeMapper.toDto(fileNode);

        long databaseSizeBeforeCreate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());

        // An entity with an existing ID cannot be created, so this API call must fail
        restFileNodeMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(fileNodeDTO)))
            .andExpect(status().isBadRequest());

        // Validate the FileNode in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void checkNameIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        // set the field null
        fileNode.setName(null);

        // Create the FileNode, which fails.
        FileNodeDTO fileNodeDTO = fileNodeMapper.toDto(fileNode);

        restFileNodeMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(fileNodeDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);

        int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void checkTypeIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        // set the field null
        fileNode.setType(null);

        // Create the FileNode, which fails.
        FileNodeDTO fileNodeDTO = fileNodeMapper.toDto(fileNode);

        restFileNodeMockMvc
            .perform(post(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(fileNodeDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);

        int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void getAllFileNodes() throws Exception {
        // Initialize the database
        insertedFileNode = fileNodeRepository.saveAndFlush(fileNode);

        // Get all the fileNodeList
        restFileNodeMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(fileNode.getId().intValue())))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].type").value(hasItem(DEFAULT_TYPE.toString())));
    }

    @Test
    @Transactional
    void getFileNode() throws Exception {
        // Initialize the database
        insertedFileNode = fileNodeRepository.saveAndFlush(fileNode);

        // Get the fileNode
        restFileNodeMockMvc
            .perform(get(ENTITY_API_URL_ID, fileNode.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(fileNode.getId().intValue()))
            .andExpect(jsonPath("$.name").value(DEFAULT_NAME))
            .andExpect(jsonPath("$.type").value(DEFAULT_TYPE.toString()));
    }

    @Test
    @Transactional
    void getNonExistingFileNode() throws Exception {
        // Get the fileNode
        restFileNodeMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingFileNode() throws Exception {
        // Initialize the database
        insertedFileNode = fileNodeRepository.saveAndFlush(fileNode);

        long databaseSizeBeforeUpdate = getRepositoryCount();
        fileNodeSearchRepository.save(fileNode);
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());

        // Update the fileNode
        FileNode updatedFileNode = fileNodeRepository.findById(fileNode.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedFileNode are not directly saved in db
        em.detach(updatedFileNode);
        updatedFileNode.name(UPDATED_NAME).type(UPDATED_TYPE);
        FileNodeDTO fileNodeDTO = fileNodeMapper.toDto(updatedFileNode);

        restFileNodeMockMvc
            .perform(
                put(ENTITY_API_URL_ID, fileNodeDTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(fileNodeDTO))
            )
            .andExpect(status().isOk());

        // Validate the FileNode in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedFileNodeToMatchAllProperties(updatedFileNode);

        await()
            .atMost(5, TimeUnit.SECONDS)
            .untilAsserted(() -> {
                int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
                assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
                List<FileNode> fileNodeSearchList = Streamable.of(fileNodeSearchRepository.findAll()).toList();
                FileNode testFileNodeSearch = fileNodeSearchList.get(searchDatabaseSizeAfter - 1);

                assertFileNodeAllPropertiesEquals(testFileNodeSearch, updatedFileNode);
            });
    }

    @Test
    @Transactional
    void putNonExistingFileNode() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        fileNode.setId(longCount.incrementAndGet());

        // Create the FileNode
        FileNodeDTO fileNodeDTO = fileNodeMapper.toDto(fileNode);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restFileNodeMockMvc
            .perform(
                put(ENTITY_API_URL_ID, fileNodeDTO.getId())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(fileNodeDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the FileNode in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void putWithIdMismatchFileNode() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        fileNode.setId(longCount.incrementAndGet());

        // Create the FileNode
        FileNodeDTO fileNodeDTO = fileNodeMapper.toDto(fileNode);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restFileNodeMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(fileNodeDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the FileNode in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamFileNode() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        fileNode.setId(longCount.incrementAndGet());

        // Create the FileNode
        FileNodeDTO fileNodeDTO = fileNodeMapper.toDto(fileNode);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restFileNodeMockMvc
            .perform(put(ENTITY_API_URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(fileNodeDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the FileNode in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void partialUpdateFileNodeWithPatch() throws Exception {
        // Initialize the database
        insertedFileNode = fileNodeRepository.saveAndFlush(fileNode);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the fileNode using partial update
        FileNode partialUpdatedFileNode = new FileNode();
        partialUpdatedFileNode.setId(fileNode.getId());

        restFileNodeMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedFileNode.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedFileNode))
            )
            .andExpect(status().isOk());

        // Validate the FileNode in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertFileNodeUpdatableFieldsEquals(createUpdateProxyForBean(partialUpdatedFileNode, fileNode), getPersistedFileNode(fileNode));
    }

    @Test
    @Transactional
    void fullUpdateFileNodeWithPatch() throws Exception {
        // Initialize the database
        insertedFileNode = fileNodeRepository.saveAndFlush(fileNode);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the fileNode using partial update
        FileNode partialUpdatedFileNode = new FileNode();
        partialUpdatedFileNode.setId(fileNode.getId());

        partialUpdatedFileNode.name(UPDATED_NAME).type(UPDATED_TYPE);

        restFileNodeMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedFileNode.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedFileNode))
            )
            .andExpect(status().isOk());

        // Validate the FileNode in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertFileNodeUpdatableFieldsEquals(partialUpdatedFileNode, getPersistedFileNode(partialUpdatedFileNode));
    }

    @Test
    @Transactional
    void patchNonExistingFileNode() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        fileNode.setId(longCount.incrementAndGet());

        // Create the FileNode
        FileNodeDTO fileNodeDTO = fileNodeMapper.toDto(fileNode);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restFileNodeMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, fileNodeDTO.getId())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(fileNodeDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the FileNode in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void patchWithIdMismatchFileNode() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        fileNode.setId(longCount.incrementAndGet());

        // Create the FileNode
        FileNodeDTO fileNodeDTO = fileNodeMapper.toDto(fileNode);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restFileNodeMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .with(csrf())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(fileNodeDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the FileNode in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamFileNode() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        fileNode.setId(longCount.incrementAndGet());

        // Create the FileNode
        FileNodeDTO fileNodeDTO = fileNodeMapper.toDto(fileNode);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restFileNodeMockMvc
            .perform(
                patch(ENTITY_API_URL).with(csrf()).contentType("application/merge-patch+json").content(om.writeValueAsBytes(fileNodeDTO))
            )
            .andExpect(status().isMethodNotAllowed());

        // Validate the FileNode in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore);
    }

    @Test
    @Transactional
    void deleteFileNode() throws Exception {
        // Initialize the database
        insertedFileNode = fileNodeRepository.saveAndFlush(fileNode);
        fileNodeRepository.save(fileNode);
        fileNodeSearchRepository.save(fileNode);

        long databaseSizeBeforeDelete = getRepositoryCount();
        int searchDatabaseSizeBefore = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        assertThat(searchDatabaseSizeBefore).isEqualTo(databaseSizeBeforeDelete);

        // Delete the fileNode
        restFileNodeMockMvc
            .perform(delete(ENTITY_API_URL_ID, fileNode.getId()).with(csrf()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
        int searchDatabaseSizeAfter = IterableUtil.sizeOf(fileNodeSearchRepository.findAll());
        assertThat(searchDatabaseSizeAfter).isEqualTo(searchDatabaseSizeBefore - 1);
    }

    @Test
    @Transactional
    void searchFileNode() throws Exception {
        // Initialize the database
        insertedFileNode = fileNodeRepository.saveAndFlush(fileNode);
        fileNodeSearchRepository.save(fileNode);

        // Search the fileNode
        restFileNodeMockMvc
            .perform(get(ENTITY_SEARCH_API_URL + "?query=id:" + fileNode.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(fileNode.getId().intValue())))
            .andExpect(jsonPath("$.[*].name").value(hasItem(DEFAULT_NAME)))
            .andExpect(jsonPath("$.[*].type").value(hasItem(DEFAULT_TYPE.toString())));
    }

    protected long getRepositoryCount() {
        return fileNodeRepository.count();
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

    protected FileNode getPersistedFileNode(FileNode fileNode) {
        return fileNodeRepository.findById(fileNode.getId()).orElseThrow();
    }

    protected void assertPersistedFileNodeToMatchAllProperties(FileNode expectedFileNode) {
        assertFileNodeAllPropertiesEquals(expectedFileNode, getPersistedFileNode(expectedFileNode));
    }

    protected void assertPersistedFileNodeToMatchUpdatableProperties(FileNode expectedFileNode) {
        assertFileNodeAllUpdatablePropertiesEquals(expectedFileNode, getPersistedFileNode(expectedFileNode));
    }
}
