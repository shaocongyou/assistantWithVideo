package com.mycompany.myapp.service;

import com.mycompany.myapp.domain.FileNode;
import com.mycompany.myapp.repository.FileNodeRepository;
import com.mycompany.myapp.repository.search.FileNodeSearchRepository;
import com.mycompany.myapp.service.dto.FileNodeDTO;
import com.mycompany.myapp.service.mapper.FileNodeMapper;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.mycompany.myapp.domain.FileNode}.
 */
@Service
@Transactional
public class FileNodeService {

    private static final Logger LOG = LoggerFactory.getLogger(FileNodeService.class);

    private final FileNodeRepository fileNodeRepository;

    private final FileNodeMapper fileNodeMapper;

    private final FileNodeSearchRepository fileNodeSearchRepository;

    public FileNodeService(
        FileNodeRepository fileNodeRepository,
        FileNodeMapper fileNodeMapper,
        FileNodeSearchRepository fileNodeSearchRepository
    ) {
        this.fileNodeRepository = fileNodeRepository;
        this.fileNodeMapper = fileNodeMapper;
        this.fileNodeSearchRepository = fileNodeSearchRepository;
    }

    /**
     * Save a fileNode.
     *
     * @param fileNodeDTO the entity to save.
     * @return the persisted entity.
     */
    public FileNodeDTO save(FileNodeDTO fileNodeDTO) {
        LOG.debug("Request to save FileNode : {}", fileNodeDTO);
        FileNode fileNode = fileNodeMapper.toEntity(fileNodeDTO);
        fileNode = fileNodeRepository.save(fileNode);
        fileNodeSearchRepository.index(fileNode);
        return fileNodeMapper.toDto(fileNode);
    }

    /**
     * Update a fileNode.
     *
     * @param fileNodeDTO the entity to save.
     * @return the persisted entity.
     */
    public FileNodeDTO update(FileNodeDTO fileNodeDTO) {
        LOG.debug("Request to update FileNode : {}", fileNodeDTO);
        FileNode fileNode = fileNodeMapper.toEntity(fileNodeDTO);
        fileNode = fileNodeRepository.save(fileNode);
        fileNodeSearchRepository.index(fileNode);
        return fileNodeMapper.toDto(fileNode);
    }

    /**
     * Partially update a fileNode.
     *
     * @param fileNodeDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<FileNodeDTO> partialUpdate(FileNodeDTO fileNodeDTO) {
        LOG.debug("Request to partially update FileNode : {}", fileNodeDTO);

        return fileNodeRepository
            .findById(fileNodeDTO.getId())
            .map(existingFileNode -> {
                fileNodeMapper.partialUpdate(existingFileNode, fileNodeDTO);

                return existingFileNode;
            })
            .map(fileNodeRepository::save)
            .map(savedFileNode -> {
                fileNodeSearchRepository.index(savedFileNode);
                return savedFileNode;
            })
            .map(fileNodeMapper::toDto);
    }

    /**
     * Get all the fileNodes.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<FileNodeDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all FileNodes");
        return fileNodeRepository.findAll(pageable).map(fileNodeMapper::toDto);
    }

    /**
     * Get one fileNode by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<FileNodeDTO> findOne(Long id) {
        LOG.debug("Request to get FileNode : {}", id);
        return fileNodeRepository.findById(id).map(fileNodeMapper::toDto);
    }

    /**
     * Delete the fileNode by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete FileNode : {}", id);
        fileNodeRepository.deleteById(id);
        fileNodeSearchRepository.deleteFromIndexById(id);
    }

    /**
     * Search for the fileNode corresponding to the query.
     *
     * @param query the query of the search.
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<FileNodeDTO> search(String query, Pageable pageable) {
        LOG.debug("Request to search for a page of FileNodes for query {}", query);
        return fileNodeSearchRepository.search(query, pageable).map(fileNodeMapper::toDto);
    }
}
