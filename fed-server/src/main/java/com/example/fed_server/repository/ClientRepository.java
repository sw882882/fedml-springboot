package com.example.fed_server.repository;

import com.example.fed_server.entity.Client;
import com.example.fed_server.entity.ClientStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClientRepository extends JpaRepository<Client, UUID> {

  Optional<Client> findByName(String name);

  List<Client> findByStatus(ClientStatus status);
}
