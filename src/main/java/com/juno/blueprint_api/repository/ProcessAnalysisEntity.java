package com.juno.blueprint_api.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.util.UUID;

@Entity
@Table(name = "process_analysis")
class ProcessAnalysisEntity implements Persistable<UUID> {
    @Id
    private UUID id;

    @Lob
    @Column(name = "result_json", nullable = false)
    private String resultJson;

    @Transient
    private boolean newEntity = true;

    protected ProcessAnalysisEntity() {
    }

    ProcessAnalysisEntity(UUID id, String resultJson) {
        this.id = id;
        this.resultJson = resultJson;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    String getResultJson() {
        return resultJson;
    }

    @PostLoad
    @PostPersist
    private void markPersisted() {
        newEntity = false;
    }
}
