package com.mycompany.myapp.repository;

import com.mycompany.myapp.domain.FileNode;
import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the FileNode entity.
 */
@SuppressWarnings("unused")
@Repository
public interface FileNodeRepository extends JpaRepository<FileNode, Long> {
    @Query("select fileNode from FileNode fileNode where fileNode.user.login = ?#{authentication.name}")
    List<FileNode> findByUserIsCurrentUser();

    /**
     * 查询用户的所有节点
     */
    List<FileNode> findByUserLogin(String login);

    /**
     * 查询指定父节点下的子节点
     */
    List<FileNode> findByParentIdAndUserLogin(Long parentId, String login);

    /**
     * 查询用户的根节点（parent 为空）
     */
    List<FileNode> findByParentIsNullAndUserLogin(String login);

    /**
     * 查询节点的所有直接子节点
     */
    @Query("SELECT f FROM FileNode f WHERE f.parent.id = :parentId")
    List<FileNode> findDirectChildren(@Param("parentId") Long parentId);
}
