package com.example.SFixMobile.controller;

import com.example.SFixMobile.service.MercadoPagoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class MercadoPagoController {
    private final MercadoPagoService mercadoPagoService;

    public MercadoPagoController(MercadoPagoService mercadoPagoService) {
        this.mercadoPagoService = mercadoPagoService;
    }

    @GetMapping("/api/cobros/mercadopago/config")
    public Map<String, Object> config() {
        return Map.of(
            "configured", mercadoPagoService.isConfigured(),
            "sandbox", mercadoPagoService.isSandbox(),
            "publicKeyConfigured", mercadoPagoService.isPublicKeyConfigured()
        );
    }

    @PostMapping("/api/cobros/mercadopago/preferencia")
    public MercadoPagoService.PreferenceResult createPreference(@RequestBody PreferenceRequest request) {
        return mercadoPagoService.createPreference(
            request.codigoTicket(),
            request.metodoPago(),
            request.observacion()
        );
    }

    @GetMapping("/api/cobros/mercadopago/verificar")
    public MercadoPagoService.VerificationResult verify(
        @RequestParam String ticket,
        @RequestParam(required = false) String metodoPago,
        @RequestParam(required = false) String observacion
    ) {
        return mercadoPagoService.verifyByTicket(ticket, metodoPago, observacion);
    }

    @PostMapping("/api/webhooks/mercadopago")
    public ResponseEntity<Void> webhook(
        @RequestParam(name = "data.id", required = false) String queryDataId,
        @RequestBody(required = false) Map<String, Object> body
    ) {
        String paymentId = queryDataId;
        if ((paymentId == null || paymentId.isBlank()) && body != null && body.get("data") instanceof Map<?, ?> data) {
            Object id = data.get("id");
            if (id != null) paymentId = String.valueOf(id);
        }
        mercadoPagoService.handleWebhookPayment(paymentId);
        return ResponseEntity.ok().build();
    }

    public record PreferenceRequest(String codigoTicket, String metodoPago, String observacion) {}
}
