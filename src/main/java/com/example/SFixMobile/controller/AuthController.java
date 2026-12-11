package com.example.SFixMobile.controller;

import com.example.SFixMobile.model.AppUser;
import com.example.SFixMobile.repository.AppUserRepository;
import com.example.SFixMobile.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthController(AppUserRepository users, PasswordEncoder encoder, JwtService jwtService) {
        this.users = users;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        AppUser user = users.findByUsername(body.getOrDefault("username", "").trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas"));
        if (!user.isActivo() || !encoder.matches(body.getOrDefault("password", ""), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
        }
        return Map.of(
            "id", user.getId(),
            "username", user.getUsername(),
            "nombre", user.getNombre(),
            "rol", user.getRol(),
            "telefono", user.getTelefono() == null ? "" : user.getTelefono(),
            "permisos", user.getPermisos(),
            "token", jwtService.generateToken(user.getUsername())
        );
    }
}
