package com.example.SFixMobile.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "ordenes")
@Getter
@Setter
public class ServiceOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String codigoTicket;
    private String cliente;
    private String procedencia;
    private String marcaEquipo;
    private String modeloEquipo;
    private String imeiSerie;
    @Column(length = 2000)
    private String fallaReportada;
    @Column(length = 2000)
    private String diagnosticoTecnico;
    @Column(length = 400)
    private String condicionesRecepcion;
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String fotoRecepcion;
    @Column(nullable = false)
    private String estado = "EN REVISION";
    @Column(precision = 12, scale = 2)
    private BigDecimal costoManoObra = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2)
    private BigDecimal costoRepuestos = BigDecimal.ZERO;
    @Column(precision = 12, scale = 2)
    private BigDecimal costoTotal = BigDecimal.ZERO;
    @Column(nullable = false)
    private LocalDateTime fechaIngreso;
}
