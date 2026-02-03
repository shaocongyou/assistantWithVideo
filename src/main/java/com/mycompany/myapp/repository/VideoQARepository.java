package com.mycompany.myapp.repository;

import com.mycompany.myapp.domain.VideoQA;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the VideoQA entity.
 */
@SuppressWarnings("unused")
@Repository
public interface VideoQARepository extends JpaRepository<VideoQA, Long> {}
