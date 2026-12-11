package com.example.SFixMobile.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cobros")
@Getter
@Setter
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigoTicket;
    private String cliente;
    private String equipo;
    @Column(precision = 12, scale = 2)
    private BigDecimal montoPagado;
    @Column(precision = 12, scale = 2)
    private BigDecimal montoRecibido;
    @Column(precision = 12, scale = 2)
    private BigDecimal vuelto;
    @Column(precision = 12, scale = 2)
    private BigDecimal costoManoObra;
    @Column(precision = 12, scale = 2)
    private BigDecimal costoRepuestos;
    private String metodoPago;
    private String numeroOperacion;
    @Column(length = 30)
    private String numeroBoleta;
    @Column(length = 300)
    private String observacion;
    @Column(length = 30)
    private String pasarela;
    @Column(length = 120)
    private String referenciaExterna;
    @Column(nullable = false)
    private LocalDateTime fechaCobro;
}
