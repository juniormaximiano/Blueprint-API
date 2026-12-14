package com.juno.blueprint_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ProcessAnalysisJpaRepository extends JpaRepository<ProcessAnalysisEntity, UUID> {
}
