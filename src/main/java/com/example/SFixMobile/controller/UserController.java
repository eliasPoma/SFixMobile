package com.example.SFixMobile.controller;

import com.example.SFixMobile.model.AppUser;
import com.example.SFixMobile.repository.AppUserRepository;
import com.example.SFixMobile.security.AppPermissions;
import com.example.SFixMobile.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/api/usuarios")
public class UserController {
    private static final Set<String> ROLES = Set.of("ADMINISTRADOR", "TECNICO", "RECEPCIONISTA");

    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserController(
        AppUserRepository repository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService
    ) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @GetMapping
    public List<UserResponse> all() {
        return repository.findAll().stream().map(user -> toResponse(user, null)).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@RequestBody UserPayload payload) {
        String username = required(payload.username(), "El usuario es obligatorio");
        if (repository.findByUsername(username).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese nombre de usuario ya existe");
        }
        String password = required(payload.password(), "La contraseña es obligatoria");
        validatePassword(password);

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        applyProfile(user, payload);
        user.setActivo(true);
        return toResponse(repository.save(user), null);
    }

    @PutMapping("/{id}")
    public UserResponse update(
        @PathVariable Long id,
        @RequestBody UserPayload payload,
        Principal principal
    ) {
        AppUser user = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        boolean updatingSelf = user.getUsername().equals(principal.getName());
        String username = required(payload.username(), "El usuario es obligatorio");
        if (!user.getUsername().equals(username) && repository.findByUsername(username).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese nombre de usuario ya existe");
        }

        String role = normalizeRole(payload.rol());
        if (updatingSelf && !role.equals("ADMINISTRADOR")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes quitarte tu propio rol de administrador");
        }

        user.setUsername(username);
        if (payload.password() != null && !payload.password().isBlank()) {
            validatePassword(payload.password());
            user.setPassword(passwordEncoder.encode(payload.password()));
        }
        applyProfile(user, payload);
        AppUser saved = repository.save(user);
        String token = updatingSelf ? jwtService.generateToken(saved.getUsername()) : null;
        return toResponse(saved, token);
    }

    @PatchMapping("/{id}/activo")
    public UserResponse toggleActive(@PathVariable Long id, Principal principal) {
        AppUser user = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        if (user.getUsername().equals(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes desactivar tu propia cuenta");
        }
        user.setActivo(!user.isActivo());
        return toResponse(repository.save(user), null);
    }

    private void applyProfile(AppUser user, UserPayload payload) {
        user.setNombre(required(payload.nombre(), "El nombre es obligatorio"));
        user.setTelefono(payload.telefono() == null ? "" : payload.telefono().trim());
        user.setRol(normalizeRole(payload.rol()));
        Set<String> permissions = payload.permisos() == null ? Set.of() : Set.copyOf(payload.permisos());
        if (!AppPermissions.ALL.containsAll(permissions)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Se recibió un permiso no válido");
        }
        user.setPermisos(user.getRol().equals("ADMINISTRADOR") ? Set.of() : permissions);
    }

    private String normalizeRole(String role) {
        String normalized = required(role, "El rol es obligatorio").toUpperCase(Locale.ROOT);
        if (!ROLES.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rol no es válido");
        }
        return normalized;
    }

    private static String required(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.trim();
    }

    private static void validatePassword(String password) {
        if (password.length() < 8) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La contraseña debe tener al menos 8 caracteres"
            );
        }
    }

    private static UserResponse toResponse(AppUser user, String token) {
        return new UserResponse(
            user.getId(),
            user.getUsername(),
            user.getNombre(),
            user.getTelefono(),
            user.getRol(),
            user.isActivo(),
            Set.copyOf(user.getPermisos()),
            token
        );
    }

    public record UserPayload(
        String nombre,
        String username,
        String telefono,
        String rol,
        String password,
        Set<String> permisos
    ) {}

    public record UserResponse(
        Long id,
        String username,
        String nombre,
        String telefono,
        String rol,
        boolean activo,
        Set<String> permisos,
        String token
    ) {}
}
