package com.example.SFixMobile.controller;

import com.example.SFixMobile.model.Payment;
import com.example.SFixMobile.model.ServiceOrder;
import com.example.SFixMobile.repository.PaymentRepository;
import com.example.SFixMobile.repository.ServiceOrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/cobros")
public class PaymentController {
    private final PaymentRepository payments;
    private final ServiceOrderRepository orders;

    public PaymentController(PaymentRepository payments, ServiceOrderRepository orders) {
        this.payments = payments;
        this.orders = orders;
    }

    @GetMapping
    public List<Payment> all() {
        return payments.findAll();
    }

    @PostMapping
    @Transactional
    public Payment create(@RequestBody Payment payment) {
        ServiceOrder order = orders.findByCodigoTicket(payment.getCodigoTicket())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Orden no encontrada"));
        if ("ENTREGADO".equals(order.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La orden ya fue cobrada y entregada");
        }
        if (payment.getMontoPagado() == null || order.getCostoTotal() == null
            || payment.getMontoPagado().compareTo(order.getCostoTotal()) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto del cobro no coincide con el total de la orden");
        }
        if (payment.getMetodoPago() == null
            || !Set.of("EFECTIVO", "YAPE / PLIN", "TARJETA").contains(payment.getMetodoPago())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El método de pago no es válido");
        }
        if (!"EFECTIVO".equals(payment.getMetodoPago())
            && (payment.getNumeroOperacion() == null || payment.getNumeroOperacion().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El número de operación es obligatorio");
        }

        if ("EFECTIVO".equals(payment.getMetodoPago())) {
            BigDecimal recibido = payment.getMontoRecibido() == null ? order.getCostoTotal() : payment.getMontoRecibido();
            if (recibido.compareTo(order.getCostoTotal()) < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto recibido en efectivo es menor al total a pagar");
            }
            payment.setMontoRecibido(recibido);
            payment.setVuelto(recibido.subtract(order.getCostoTotal()));
        } else {
            payment.setMontoRecibido(order.getCostoTotal());
            payment.setVuelto(BigDecimal.ZERO);
        }

        payment.setId(null);
        payment.setCliente(order.getCliente());
        payment.setEquipo(order.getMarcaEquipo() + " " + order.getModeloEquipo());
        payment.setCostoManoObra(order.getCostoManoObra() == null ? BigDecimal.ZERO : order.getCostoManoObra());
        payment.setCostoRepuestos(order.getCostoRepuestos() == null ? BigDecimal.ZERO : order.getCostoRepuestos());
        payment.setNumeroOperacion("EFECTIVO".equals(payment.getMetodoPago())
            ? "-"
            : payment.getNumeroOperacion().trim());
        payment.setObservacion(payment.getObservacion() == null ? "" : payment.getObservacion().trim());
        payment.setPasarela(payment.getPasarela() == null || payment.getPasarela().isBlank() ? "LOCAL" : payment.getPasarela());
        payment.setNumeroBoleta(generateReceiptNumber(payments.count() + 1));
        payment.setFechaCobro(LocalDateTime.now());
        order.setEstado("ENTREGADO");
        return payments.save(payment);
    }

    public static String generateReceiptNumber(long sequence) {
        return String.format("B001-%06d", Math.max(1L, sequence));
    }
}
