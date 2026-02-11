package com.example.fed_server.repository;

import com.example.fed_server.entity.Round;
import com.example.fed_server.entity.RoundStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoundRepository extends JpaRepository<Round, Integer> {

  Optional<Round> findFirstByStatusOrderByRoundIdDesc(RoundStatus status);

  List<Round> findByStatus(RoundStatus status);

  Optional<Round> findTopByOrderByRoundIdDesc();
}
