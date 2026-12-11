package com.example.SFixMobile.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Entity
@Table(name = "repuestos")
@Getter
@Setter
public class SparePart {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String codigo;
    @Column(nullable = false)
    private String nombre;
    private String categoria;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "categoria_id")
    private SparePartCategory categoriaEntity;

    private String marcaCompatible;
    @Column(precision = 12, scale = 2)
    private BigDecimal precioCompra;
    @Column(precision = 12, scale = 2)
    private BigDecimal precioVenta;
    @Column(nullable = false)
    private Integer stockActual = 0;
    @Column(nullable = false)
    private Integer stockMinimo = 0;
}
