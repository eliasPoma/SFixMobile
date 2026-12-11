package com.example.SFixMobile;

import com.example.SFixMobile.controller.PaymentController;
import com.example.SFixMobile.model.Payment;
import com.example.SFixMobile.model.ServiceOrder;
import com.example.SFixMobile.repository.PaymentRepository;
import com.example.SFixMobile.repository.ServiceOrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentControllerTest {
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final ServiceOrderRepository orders = mock(ServiceOrderRepository.class);
    private final PaymentController controller = new PaymentController(payments, orders);

    @Test
    void rejectsPaymentWhenAmountDoesNotMatchOrderTotal() {
        ServiceOrder order = order();
        when(orders.findByCodigoTicket("OT-2026-007")).thenReturn(Optional.of(order));
        Payment payment = payment(new BigDecimal("49.99"));

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> controller.create(payment)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("REPARADO", order.getEstado());
        verify(payments, never()).save(payment);
    }

    @Test
    void matchingPaymentMarksOrderDelivered() {
        ServiceOrder order = order();
        when(orders.findByCodigoTicket("OT-2026-007")).thenReturn(Optional.of(order));
        Payment payment = payment(new BigDecimal("50.00"));
        when(payments.save(payment)).thenReturn(payment);

        controller.create(payment);

        assertEquals("ENTREGADO", order.getEstado());
        assertEquals("Cliente", payment.getCliente());
        assertEquals("Apple iPhone", payment.getEquipo());
        assertEquals("-", payment.getNumeroOperacion());
        verify(payments).save(payment);
    }

    private static ServiceOrder order() {
        ServiceOrder order = new ServiceOrder();
        order.setCodigoTicket("OT-2026-007");
        order.setCliente("Cliente");
        order.setMarcaEquipo("Apple");
        order.setModeloEquipo("iPhone");
        order.setEstado("REPARADO");
        order.setCostoTotal(new BigDecimal("50.00"));
        return order;
    }

    private static Payment payment(BigDecimal amount) {
        Payment payment = new Payment();
        payment.setCodigoTicket("OT-2026-007");
        payment.setMontoPagado(amount);
        payment.setMetodoPago("EFECTIVO");
        return payment;
    }
}
