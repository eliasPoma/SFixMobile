package com.example.SFixMobile.controller;

import com.example.SFixMobile.model.Client;
import com.example.SFixMobile.repository.ClientRepository;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/clientes")
public class ClientController {
    private final ClientRepository repository;

    public ClientController(ClientRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<Client> all() {
        return repository.findAll();
    }

    @PostMapping
    public Client create(@RequestBody Client client) {
        client.setId(null);
        return repository.save(client);
    }
}
