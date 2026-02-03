package com.mycompany.myapp.repository;

import com.mycompany.myapp.domain.FileNode;
import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the FileNode entity.
 */
@SuppressWarnings("unused")
@Repository
public interface FileNodeRepository extends JpaRepository<FileNode, Long> {
    @Query("select fileNode from FileNode fileNode where fileNode.user.login = ?#{authentication.name}")
    List<FileNode> findByUserIsCurrentUser();
}
