package com.fifteenminutecity.domain.port;

import com.fifteenminutecity.domain.model.Analysis;
import java.util.Optional;
import java.util.UUID;

/** Keeps finished analyses. */
public interface AnalysisRepository {

    void save(Analysis analysis);

    /** Empty when there is no analysis with this id. */
    Optional<Analysis> findById(UUID id);
}
