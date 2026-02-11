package com.example.fed_server.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.example.fed_server.entity.Round;
import com.example.fed_server.repository.RoundRepository;
import com.example.fed_server.repository.UpdateRepository;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

public class RoundServiceTest {

  private RoundRepository roundRepository;
  private UpdateRepository updateRepository;
  private RoundService roundService;

  @BeforeEach
  void setUp() {
    roundRepository = Mockito.mock(RoundRepository.class);
    updateRepository = Mockito.mock(UpdateRepository.class);
    roundService = new RoundService(roundRepository, updateRepository);
  }

  @Test
  void shouldCloseRoundWhenMinClientsReached() {
    Round round = new Round(3, 120);
    round.setRoundId(1);

    when(updateRepository.countByRoundId(1)).thenReturn(3L);

    assertTrue(roundService.shouldCloseRound(round));
  }

  @Test
  void shouldCloseRoundWhenTimeoutReachedWithUpdates() {
    Round round = new Round(3, 120);
    round.setRoundId(2);
    round.setCreatedAt(LocalDateTime.now().minusSeconds(200));

    when(updateRepository.countByRoundId(2)).thenReturn(1L);

    assertTrue(roundService.shouldCloseRound(round));
  }

  @Test
  void shouldNotCloseRoundWhenTimeoutReachedWithoutUpdates() {
    Round round = new Round(3, 120);
    round.setRoundId(3);
    round.setCreatedAt(LocalDateTime.now().minusSeconds(200));

    when(updateRepository.countByRoundId(3)).thenReturn(0L);

    assertFalse(roundService.shouldCloseRound(round));
  }
}
