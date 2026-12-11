package com.example.SFixMobile.controller;

import com.example.SFixMobile.model.Payment;
import com.example.SFixMobile.model.ServiceOrder;
import com.example.SFixMobile.repository.PaymentRepository;
import com.example.SFixMobile.repository.ServiceOrderRepository;
import com.example.SFixMobile.repository.SparePartRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private static final ZoneId BUSINESS_TIME_ZONE = ZoneId.of("America/Lima");

    private final PaymentRepository payments;
    private final ServiceOrderRepository orders;
    private final SparePartRepository parts;

    public DashboardController(
        PaymentRepository payments,
        ServiceOrderRepository orders,
        SparePartRepository parts
    ) {
        this.payments = payments;
        this.orders = orders;
        this.parts = parts;
    }

    @GetMapping
    public DashboardSummary summary() {
        LocalDate today = LocalDate.now(BUSINESS_TIME_ZONE);
        LocalDateTime yearStart = today.withDayOfYear(1).atStartOfDay();
        LocalDateTime yearEnd = today.plusYears(1).withDayOfYear(1).atStartOfDay();
        List<Payment> yearPayments = payments.findAllByFechaCobroBetween(yearStart, yearEnd);
        BigDecimal todayIncome = BigDecimal.ZERO;
        BigDecimal monthIncome = BigDecimal.ZERO;
        BigDecimal yearIncome = BigDecimal.ZERO;
        List<BigDecimal> monthlyIncome = new ArrayList<>();
        for (int month = 0; month < 12; month++) monthlyIncome.add(BigDecimal.ZERO);
        Map<String, BigDecimal> paymentMethods = new TreeMap<>();

        for (Payment payment : yearPayments) {
            LocalDateTime paymentDate = payment.getFechaCobro();
            BigDecimal amount = payment.getMontoPagado() == null
                ? BigDecimal.ZERO
                : payment.getMontoPagado();
            yearIncome = yearIncome.add(amount);
            int monthIndex = paymentDate.getMonthValue() - 1;
            monthlyIncome.set(monthIndex, monthlyIncome.get(monthIndex).add(amount));

            if (paymentDate.toLocalDate().equals(today)) todayIncome = todayIncome.add(amount);
            if (paymentDate.getYear() == today.getYear() && paymentDate.getMonth() == today.getMonth()) {
                monthIncome = monthIncome.add(amount);
                String method = payment.getMetodoPago() == null
                    ? "SIN ESPECIFICAR"
                    : payment.getMetodoPago();
                paymentMethods.merge(method, amount, BigDecimal::add);
            }
        }

        List<MonthlyIncome> monthlySummary = new ArrayList<>();
        for (int index = 0; index < monthlyIncome.size(); index++) {
            monthlySummary.add(new MonthlyIncome(index + 1, monthlyIncome.get(index)));
        }
        List<PaymentMethodIncome> paymentMethodSummary = paymentMethods.entrySet().stream()
            .map(entry -> new PaymentMethodIncome(entry.getKey(), entry.getValue()))
            .toList();

        long repairedOrders = orders.countByEstado("REPARADO") + orders.countByEstado("ENTREGADO");
        long ordersInReview = orders.countByEstado("EN REVISION");
        long criticalStock = parts.findAll().stream()
            .filter(part -> part.getStockActual() <= part.getStockMinimo())
            .count();
        List<RecentOrder> recentOrders = orders.findTop5ByOrderByFechaIngresoDesc().stream()
            .map(DashboardController::toRecentOrder)
            .toList();

        return new DashboardSummary(
            todayIncome,
            monthIncome,
            yearIncome,
            ordersInReview,
            repairedOrders,
            criticalStock,
            monthlySummary,
            paymentMethodSummary,
            recentOrders
        );
    }

    private static RecentOrder toRecentOrder(ServiceOrder order) {
        return new RecentOrder(
            order.getId(),
            order.getCodigoTicket(),
            order.getCliente(),
            order.getMarcaEquipo() + " " + order.getModeloEquipo(),
            order.getFallaReportada(),
            order.getEstado(),
            order.getCostoTotal()
        );
    }

    public record DashboardSummary(
        BigDecimal incomeToday,
        BigDecimal incomeThisMonth,
        BigDecimal incomeThisYear,
        long ordersInReview,
        long repairedOrders,
        long criticalStockItems,
        List<MonthlyIncome> monthlyIncome,
        List<PaymentMethodIncome> paymentMethodIncome,
        List<RecentOrder> recentOrders
    ) {}

    public record MonthlyIncome(int month, BigDecimal amount) {}

    public record PaymentMethodIncome(String method, BigDecimal amount) {}

    public record RecentOrder(
        Long id,
        String ticket,
        String client,
        String equipment,
        String issue,
        String status,
        BigDecimal total
    ) {}
}
