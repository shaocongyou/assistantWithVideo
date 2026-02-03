package com.mycompany.myapp.repository;

import com.mycompany.myapp.domain.Subtitle;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Subtitle entity.
 */
@SuppressWarnings("unused")
@Repository
public interface SubtitleRepository extends JpaRepository<Subtitle, Long> {}
