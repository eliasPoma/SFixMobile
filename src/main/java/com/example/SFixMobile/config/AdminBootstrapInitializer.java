package com.example.SFixMobile.config;

import com.example.SFixMobile.model.AppUser;
import com.example.SFixMobile.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrapInitializer implements ApplicationRunner {
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;
    private final String nombre;

    public AdminBootstrapInitializer(
        AppUserRepository users,
        PasswordEncoder passwordEncoder,
        @Value("${admin.bootstrap.username:}") String username,
        @Value("${admin.bootstrap.password:}") String password,
        @Value("${admin.bootstrap.nombre:Administrador}") String nombre
    ) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.username = username == null ? "" : username.trim();
        this.password = password == null ? "" : password.trim();
        this.nombre = nombre == null || nombre.isBlank() ? "Administrador" : nombre.trim();
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.count() > 0 || username.isEmpty() || password.isEmpty()) {
            return;
        }
        AppUser admin = new AppUser();
        admin.setUsername(username);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setNombre(nombre);
        admin.setRol("ADMINISTRADOR");
        admin.setActivo(true);
        users.save(admin);
    }
}
