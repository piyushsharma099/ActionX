package com.actionx.events.domain;

import com.actionx.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "saved_searches")
public class SavedSearch extends BaseEntity {
    private String username;
    private String name;
    @Column(columnDefinition = "TEXT")
    private String filtersJson;
    private String sortOrder;

    protected SavedSearch() {}
    public SavedSearch(String username, String name, String filtersJson, String sortOrder) {
        this.username = username;
        this.name = name;
        this.filtersJson = filtersJson;
        this.sortOrder = sortOrder;
    }
    public String getUsername() { return username; }
    public String getName() { return name; }
    public String getFiltersJson() { return filtersJson; }
    public String getSortOrder() { return sortOrder; }
    public void rename(String name) { this.name = name; }
}
