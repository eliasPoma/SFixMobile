package com.example.SFixMobile.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "egresos_caja")
@Getter
@Setter
public class CashExpense {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String concepto;

    @Column(nullable = false, length = 40)
    private String categoria;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal monto;

    @Column(nullable = false, length = 30)
    private String metodoPago;

    @Column(length = 250)
    private String observacion;

    @Column(length = 80)
    private String usuarioRegistro;

    @Column(nullable = false)
    private LocalDateTime fechaEgreso;
}
