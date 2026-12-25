package com.actionx.events.repository;

import com.actionx.events.domain.SavedSearch;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedSearchRepository extends JpaRepository<SavedSearch, UUID> {
    List<SavedSearch> findByUsernameOrderByNameAsc(String username);
}
