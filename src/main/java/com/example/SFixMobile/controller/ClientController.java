package com.example.SFixMobile.controller;

import com.example.SFixMobile.model.Client;
import com.example.SFixMobile.repository.ClientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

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
        if (client.getLocalAliado() == null || client.getLocalAliado().isBlank()) {
            client.setLocalAliado("-");
        }
        return repository.save(client);
    }

    @PutMapping("/{id}")
    public Client update(@PathVariable Long id, @RequestBody Client updated) {
        Client existing = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
        if (updated.getNombre() != null && !updated.getNombre().isBlank()) {
            existing.setNombre(updated.getNombre().trim());
        }
        if (updated.getTipoDocumento() != null && !updated.getTipoDocumento().isBlank()) {
            existing.setTipoDocumento(updated.getTipoDocumento().trim());
        }
        if (updated.getDocumento() != null && !updated.getDocumento().isBlank()) {
            existing.setDocumento(updated.getDocumento().trim());
        }
        existing.setTelefono(updated.getTelefono() == null ? "" : updated.getTelefono().trim());
        existing.setCorreo(updated.getCorreo() == null ? "" : updated.getCorreo().trim());
        String procedencia = updated.getProcedencia() == null || updated.getProcedencia().isBlank()
            ? existing.getProcedencia()
            : updated.getProcedencia().trim();
        existing.setProcedencia(procedencia);
        if ("ALIADO".equals(procedencia)) {
            existing.setLocalAliado(updated.getLocalAliado() == null || updated.getLocalAliado().isBlank()
                ? "-"
                : updated.getLocalAliado().trim());
        } else {
            existing.setLocalAliado("-");
        }
        return repository.save(existing);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente no encontrado");
        }
        repository.deleteById(id);
    }
}
