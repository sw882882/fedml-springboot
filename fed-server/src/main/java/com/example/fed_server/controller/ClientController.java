package com.example.fed_server.controller;

import com.example.fed_server.dto.GlobalModelInfo;
import com.example.fed_server.dto.RegisterClientRequest;
import com.example.fed_server.dto.RegisterClientResponse;
import com.example.fed_server.entity.Client;
import com.example.fed_server.service.ClientService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/clients")
public class ClientController {

  private final ClientService clientService;

  public ClientController(ClientService clientService) {
    this.clientService = clientService;
  }

  @PostMapping("/register")
  public ResponseEntity<RegisterClientResponse>
  registerClient(@RequestBody RegisterClientRequest request) {
    Client client = clientService.registerClient(request.getName());
    RegisterClientResponse response =
        new RegisterClientResponse(client.getClientId());
    return ResponseEntity.ok(response);
  }
}
