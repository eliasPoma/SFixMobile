package com.example.SFixMobile.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "movimientos_inventario")
@Getter
@Setter
public class InventoryMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long repuestoId;

    @Column(length = 40)
    private String codigoRepuesto;

    @Column(length = 140)
    private String nombreRepuesto;

    @Column(nullable = false, length = 30)
    private String tipoMovimiento; // ENTRADA, SALIDA, ASIGNACION_ORDEN, DEVOLUCION_ORDEN, AJUSTE

    @Column(nullable = false)
    private Integer cantidad;

    @Column(nullable = false)
    private Integer stockAnterior;

    @Column(nullable = false)
    private Integer stockNuevo;

    @Column(length = 250)
    private String motivo;

    @Column(length = 80)
    private String usuario;

    @Column(nullable = false)
    private LocalDateTime fecha;
}
