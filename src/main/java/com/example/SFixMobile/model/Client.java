package com.example.SFixMobile.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "clientes")
@Getter
@Setter
public class Client {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String nombre;
    private String tipoDocumento;
    private String documento;
    private String telefono;
    private String correo;
    @Column(nullable = false)
    private String procedencia = "DIRECTO";
    private String localAliado = "-";
}
