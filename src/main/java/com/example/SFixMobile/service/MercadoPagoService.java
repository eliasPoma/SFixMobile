package com.example.SFixMobile.service;

import com.example.SFixMobile.controller.PaymentController;
import com.example.SFixMobile.model.Payment;
import com.example.SFixMobile.model.ServiceOrder;
import com.example.SFixMobile.repository.PaymentRepository;
import com.example.SFixMobile.repository.ServiceOrderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class MercadoPagoService {
    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
        new ParameterizedTypeReference<>() {};

    private final RestClient restClient;
    private final PaymentRepository payments;
    private final ServiceOrderRepository orders;
    private final String accessToken;
    private final String publicKey;
    private final String frontendUrl;
    private final String webhookUrl;

    public MercadoPagoService(
        PaymentRepository payments,
        ServiceOrderRepository orders,
        @Value("${mercadopago.access-token:}") String accessToken,
        @Value("${mercadopago.public-key:}") String publicKey,
        @Value("${mercadopago.frontend-url:http://localhost:5173}") String frontendUrl,
        @Value("${mercadopago.webhook-url:}") String webhookUrl
    ) {
        this.payments = payments;
        this.orders = orders;
        this.accessToken = accessToken == null ? "" : accessToken.trim();
        this.publicKey = publicKey == null ? "" : publicKey.trim();
        this.frontendUrl = frontendUrl == null || frontendUrl.isBlank() ? "http://localhost:5173" : frontendUrl.trim();
        this.webhookUrl = webhookUrl == null ? "" : webhookUrl.trim();
        this.restClient = RestClient.builder()
            .baseUrl("https://api.mercadopago.com")
            .build();
    }

    public boolean isConfigured() {
        return !accessToken.isBlank();
    }

    public boolean isSandbox() {
        return accessToken.startsWith("TEST-");
    }

    public boolean isPublicKeyConfigured() {
        return !publicKey.isBlank();
    }

    public PreferenceResult createPreference(String codigoTicket, String metodoPago, String observacion) {
        requireConfigured();

        ServiceOrder order = orders.findByCodigoTicket(codigoTicket)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Orden no encontrada"));
        if ("ENTREGADO".equals(order.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La orden ya fue cobrada y entregada");
        }
        if (order.getCostoTotal() == null || order.getCostoTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La orden debe tener un monto mayor a S/ 0.00");
        }

        String encodedTicket = URLEncoder.encode(order.getCodigoTicket(), StandardCharsets.UTF_8);
        String encodedMethod = URLEncoder.encode(metodoPago == null ? "TARJETA" : metodoPago, StandardCharsets.UTF_8);

        Map<String, Object> item = new HashMap<>();
        item.put("id", order.getCodigoTicket());
        item.put("title", "S-Fix Mobile · " + order.getCodigoTicket() + " (" + order.getMarcaEquipo() + " " + order.getModeloEquipo() + ")");
        item.put("description", "Servicio técnico para " + order.getCliente());
        item.put("category_id", "services");
        item.put("quantity", 1);
        item.put("currency_id", "PEN");
        item.put("unit_price", order.getCostoTotal());

        Map<String, Object> backUrls = Map.of(
            "success", frontendUrl + "/pago-confirmado?mp_status=approved&ticket=" + encodedTicket + "&metodo=" + encodedMethod,
            "pending", frontendUrl + "/pago-confirmado?mp_status=pending&ticket=" + encodedTicket + "&metodo=" + encodedMethod,
            "failure", frontendUrl + "/pago-confirmado?mp_status=failure&ticket=" + encodedTicket + "&metodo=" + encodedMethod
        );

        Map<String, Object> payload = new HashMap<>();
        payload.put("items", List.of(item));
        payload.put("external_reference", order.getCodigoTicket());
        payload.put("statement_descriptor", "SFIX MOBILE");
        payload.put("back_urls", backUrls);
        if (!frontendUrl.startsWith("http://localhost") && !frontendUrl.startsWith("http://127.0.0.1")) {
            payload.put("auto_return", "approved");
        }
        if (!webhookUrl.isBlank()) {
            payload.put("notification_url", webhookUrl);
        }

        Map<String, Object> response;
        try {
            response = restClient.post()
                .uri("/checkout/preferences")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(MAP_TYPE);
        } catch (RestClientResponseException ex) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Mercado Pago rechazó la solicitud (" + ex.getStatusCode().value() + "): " + ex.getResponseBodyAsString()
            );
        } catch (Exception ex) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "No se pudo conectar con Mercado Pago: " + ex.getMessage()
            );
        }

        if (response == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Respuesta vacía de Mercado Pago");
        }

        String preferenceId = stringVal(response.get("id"));
        String initPoint = stringVal(response.get("init_point"));
        String sandboxInitPoint = stringVal(response.get("sandbox_init_point"));
        String checkoutUrl = isSandbox() && !sandboxInitPoint.isBlank() ? sandboxInitPoint : initPoint;

        return new PreferenceResult(
            preferenceId,
            checkoutUrl,
            isSandbox(),
            order.getCodigoTicket(),
            order.getCostoTotal(),
            metodoPago == null ? "TARJETA" : metodoPago
        );
    }

    @Transactional
    public VerificationResult verifyByTicket(String codigoTicket, String fallbackMethod, String observacion) {
        Optional<Payment> existing = payments.findByCodigoTicket(codigoTicket);
        if (existing.isPresent()) {
            return new VerificationResult(true, "approved", "accredited", existing.get());
        }

        requireConfigured();

        Map<String, Object> response;
        try {
            response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                    .path("/v1/payments/search")
                    .queryParam("external_reference", codigoTicket)
                    .queryParam("sort", "date_created")
                    .queryParam("criteria", "desc")
                    .build())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve()
                .body(MAP_TYPE);
        } catch (RestClientResponseException ex) {
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Error consultando pago en Mercado Pago (" + ex.getStatusCode().value() + ")"
            );
        }

        if (response == null || !(response.get("results") instanceof List<?> results) || results.isEmpty()) {
            return new VerificationResult(false, "pending", "", null);
        }

        String latestStatus = "";
        String latestStatusDetail = "";
        for (Object item : results) {
            if (!(item instanceof Map<?, ?> paymentData)) continue;
            String status = stringVal(paymentData.get("status"));
            String detail = stringVal(paymentData.get("status_detail"));
            if (latestStatus.isBlank() && !status.isBlank()) {
                latestStatus = status;
                latestStatusDetail = detail;
            }
            if ("approved".equalsIgnoreCase(status)) {
                Payment saved = registerApprovedMercadoPagoPayment(paymentData, codigoTicket, fallbackMethod, observacion);
                return new VerificationResult(true, "approved", detail, saved);
            }
        }

        return new VerificationResult(false, latestStatus.isBlank() ? "pending" : latestStatus, latestStatusDetail, null);
    }

    @Transactional
    public void handleWebhookPayment(String mpPaymentId) {
        if (!isConfigured() || mpPaymentId == null || mpPaymentId.isBlank()) {
            return;
        }
        if (payments.findByReferenciaExterna(mpPaymentId).isPresent()) {
            return;
        }

        Map<String, Object> paymentData;
        try {
            paymentData = restClient.get()
                .uri("/v1/payments/{id}", mpPaymentId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve()
                .body(MAP_TYPE);
        } catch (Exception ex) {
            return;
        }

        if (paymentData == null) return;
        String status = stringVal(paymentData.get("status"));
        String externalRef = stringVal(paymentData.get("external_reference"));
        if ("approved".equalsIgnoreCase(status) && !externalRef.isBlank()) {
            registerApprovedMercadoPagoPayment(paymentData, externalRef, null, "");
        }
    }

    private Payment registerApprovedMercadoPagoPayment(
        Map<?, ?> mpPayment,
        String codigoTicket,
        String fallbackMethod,
        String observacion
    ) {
        Optional<Payment> alreadySaved = payments.findByCodigoTicket(codigoTicket);
        if (alreadySaved.isPresent()) {
            return alreadySaved.get();
        }

        ServiceOrder order = orders.findByCodigoTicket(codigoTicket)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Orden no encontrada"));

        String mpId = stringVal(mpPayment.get("id"));
        String mpMethodId = stringVal(mpPayment.get("payment_method_id")).toLowerCase();
        String resolvedMethod = mpMethodId.contains("yape") || mpMethodId.contains("plin")
            ? "YAPE / PLIN"
            : (fallbackMethod != null && !fallbackMethod.isBlank() ? fallbackMethod : "TARJETA");

        Payment payment = new Payment();
        payment.setCodigoTicket(order.getCodigoTicket());
        payment.setCliente(order.getCliente());
        payment.setEquipo(order.getMarcaEquipo() + " " + order.getModeloEquipo());
        payment.setMontoPagado(order.getCostoTotal());
        payment.setMontoRecibido(order.getCostoTotal());
        payment.setVuelto(BigDecimal.ZERO);
        payment.setCostoManoObra(order.getCostoManoObra() == null ? BigDecimal.ZERO : order.getCostoManoObra());
        payment.setCostoRepuestos(order.getCostoRepuestos() == null ? BigDecimal.ZERO : order.getCostoRepuestos());
        payment.setMetodoPago(resolvedMethod);
        payment.setNumeroOperacion(mpId.isBlank() ? "MP-" + order.getCodigoTicket() : "MP-" + mpId);
        payment.setObservacion(observacion == null ? "" : observacion.trim());
        payment.setPasarela("MERCADOPAGO");
        payment.setReferenciaExterna(mpId);
        payment.setNumeroBoleta(PaymentController.generateReceiptNumber(payments.count() + 1));
        payment.setFechaCobro(LocalDateTime.now());

        order.setEstado("ENTREGADO");
        orders.save(order);
        return payments.save(payment);
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Mercado Pago no está configurado. Agrega tu Access Token en application.properties (mercadopago.access-token) o en la variable de entorno MERCADOPAGO_ACCESS_TOKEN."
            );
        }
    }

    private static String stringVal(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    public record PreferenceResult(
        String preferenceId,
        String checkoutUrl,
        boolean sandbox,
        String codigoTicket,
        BigDecimal monto,
        String metodoPago
    ) {}

    public record VerificationResult(
        boolean approved,
        String status,
        String statusDetail,
        Payment payment
    ) {}
}
