package com.example.SFixMobile.controller;

import com.example.SFixMobile.model.ServiceOrder;
import com.example.SFixMobile.repository.ServiceOrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/public/seguimiento")
public class PublicTrackingController {
    private final ServiceOrderRepository orders;

    public PublicTrackingController(ServiceOrderRepository orders) {
        this.orders = orders;
    }

    @GetMapping("/{codigoTicket}")
    public PublicOrderStatus track(@PathVariable String codigoTicket) {
        ServiceOrder order = orders.findByCodigoTicket(codigoTicket.trim())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró ninguna orden con ese código de ticket"));

        return new PublicOrderStatus(
            order.getCodigoTicket(),
            maskClientName(order.getCliente()),
            order.getMarcaEquipo(),
            order.getModeloEquipo(),
            order.getEstado(),
            order.getFallaReportada(),
            order.getDiagnosticoTecnico(),
            order.getCondicionesRecepcion(),
            order.getCostoTotal(),
            order.getFechaIngreso()
        );
    }

    private static String maskClientName(String name) {
        if (name == null || name.isBlank()) return "Cliente";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) return parts[0];
        return parts[0] + " " + parts[1].charAt(0) + ".";
    }

    public record PublicOrderStatus(
        String codigoTicket,
        String cliente,
        String marcaEquipo,
        String modeloEquipo,
        String estado,
        String fallaReportada,
        String diagnosticoTecnico,
        String condicionesRecepcion,
        BigDecimal costoTotal,
        LocalDateTime fechaIngreso
    ) {}
}
