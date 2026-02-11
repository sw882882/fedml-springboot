package com.example.fed_server.repository;

import com.example.fed_server.entity.Update;
import com.example.fed_server.entity.UpdateStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UpdateRepository extends JpaRepository<Update, UUID> {

  Optional<Update> findByRoundIdAndClientId(Integer roundId, UUID clientId);

  List<Update> findByRoundId(Integer roundId);

  List<Update> findByRoundIdAndStatus(Integer roundId, UpdateStatus status);

  Long countByRoundId(Integer roundId);

  Long countDistinctClientIdByRoundId(Integer roundId);
}
