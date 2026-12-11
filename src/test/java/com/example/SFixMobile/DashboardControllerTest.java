package com.example.SFixMobile;

import com.example.SFixMobile.controller.DashboardController;
import com.example.SFixMobile.model.Payment;
import com.example.SFixMobile.repository.PaymentRepository;
import com.example.SFixMobile.repository.ServiceOrderRepository;
import com.example.SFixMobile.repository.SparePartRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DashboardControllerTest {
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final ServiceOrderRepository orders = mock(ServiceOrderRepository.class);
    private final SparePartRepository parts = mock(SparePartRepository.class);
    private final DashboardController controller = new DashboardController(payments, orders, parts);

    @Test
    void summaryUsesPaymentsStoredForTheCurrentYear() {
        LocalDate today = LocalDate.now(ZoneId.of("America/Lima"));
        Payment payment = new Payment();
        payment.setFechaCobro(today.atTime(10, 30));
        payment.setMontoPagado(new BigDecimal("25.50"));
        payment.setMetodoPago("EFECTIVO");
        when(payments.findAllByFechaCobroBetween(any(LocalDateTime.class), any(LocalDateTime.class)))
            .thenReturn(List.of(payment));

        DashboardController.DashboardSummary summary = controller.summary();

        assertEquals(new BigDecimal("25.50"), summary.incomeToday());
        assertEquals(new BigDecimal("25.50"), summary.incomeThisMonth());
        assertEquals(new BigDecimal("25.50"), summary.incomeThisYear());
        assertEquals(12, summary.monthlyIncome().size());
        assertEquals(new BigDecimal("25.50"), summary.monthlyIncome().get(today.getMonthValue() - 1).amount());
        assertEquals("EFECTIVO", summary.paymentMethodIncome().get(0).method());
    }
}
