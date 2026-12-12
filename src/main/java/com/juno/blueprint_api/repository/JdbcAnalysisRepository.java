package com.juno.blueprint_api.repository;

import com.juno.blueprint_api.dto.response.AnalyzeProcessResponse;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcAnalysisRepository implements AnalysisRepository {
    private final DataSource dataSource;
    private final JsonMapper mapper = JsonMapper.builder().build();

    JdbcAnalysisRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void save(AnalyzeProcessResponse analysis) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(
                     "INSERT INTO process_analysis (id, result_json) VALUES (?, ?)")) {
            statement.setObject(1, analysis.id());
            statement.setString(2, mapper.writeValueAsString(analysis));
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not save analysis " + analysis.id(), exception);
        }
    }

    @Override
    public Optional<AnalyzeProcessResponse> findById(UUID id) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement("SELECT result_json FROM process_analysis WHERE id = ?")) {
            statement.setObject(1, id);
            try (var result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapper.readValue(result.getString("result_json"), AnalyzeProcessResponse.class));
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not load analysis " + id, exception);
        }
    }
}
