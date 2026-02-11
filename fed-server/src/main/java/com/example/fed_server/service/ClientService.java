package com.example.fed_server.service;

import com.example.fed_server.entity.Client;
import com.example.fed_server.entity.ClientStatus;
import com.example.fed_server.repository.ClientRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClientService {

  private static final Logger logger =
      LoggerFactory.getLogger(ClientService.class);

  private final ClientRepository clientRepository;

  public ClientService(ClientRepository clientRepository) {
    this.clientRepository = clientRepository;
  }

  @Transactional
  public Client registerClient(String name) {
    logger.info("Registering client with name: {}", name);
    Client client = new Client(name);
    client = clientRepository.save(client);
    logger.info("Client registered successfully with ID: {}",
                client.getClientId());
    return client;
  }

  @Transactional
  public void updateLastSeen(UUID clientId) {
    Optional<Client> clientOpt = clientRepository.findById(clientId);
    if (clientOpt.isPresent()) {
      Client client = clientOpt.get();
      client.setLastSeenAt(LocalDateTime.now());
      clientRepository.save(client);
    }
  }

  public Optional<Client> getClient(UUID clientId) {
    return clientRepository.findById(clientId);
  }

  public boolean isClientActive(UUID clientId) {
    Optional<Client> clientOpt = clientRepository.findById(clientId);
    return clientOpt.isPresent() &&
        clientOpt.get().getStatus() == ClientStatus.ACTIVE;
  }
}
