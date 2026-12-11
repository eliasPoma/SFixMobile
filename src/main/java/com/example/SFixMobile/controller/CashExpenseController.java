package com.example.SFixMobile.controller;

import com.example.SFixMobile.model.CashExpense;
import com.example.SFixMobile.repository.CashExpenseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/cobros/egresos")
public class CashExpenseController {
    private final CashExpenseRepository expenses;

    public CashExpenseController(CashExpenseRepository expenses) {
        this.expenses = expenses;
    }

    @GetMapping
    public List<CashExpense> all() {
        return expenses.findAllByOrderByFechaEgresoDesc();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CashExpense create(@RequestBody CashExpense request, Authentication authentication) {
        if (request.getConcepto() == null || request.getConcepto().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El concepto del egreso es obligatorio");
        }
        if (request.getMonto() == null || request.getMonto().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto del egreso debe ser mayor a cero");
        }
        String metodo = request.getMetodoPago() == null || request.getMetodoPago().isBlank()
            ? "EFECTIVO"
            : request.getMetodoPago().trim();
        if (!Set.of("EFECTIVO", "YAPE / PLIN", "TARJETA").contains(metodo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Método de pago no válido");
        }

        CashExpense expense = new CashExpense();
        expense.setConcepto(request.getConcepto().trim());
        expense.setCategoria(request.getCategoria() == null || request.getCategoria().isBlank()
            ? "OTROS"
            : request.getCategoria().trim());
        expense.setMonto(request.getMonto());
        expense.setMetodoPago(metodo);
        expense.setObservacion(request.getObservacion() == null ? "" : request.getObservacion().trim());
        expense.setUsuarioRegistro(authentication != null ? authentication.getName() : "sistema");
        expense.setFechaEgreso(LocalDateTime.now());
        return expenses.save(expense);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!expenses.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Egreso no encontrado");
        }
        expenses.deleteById(id);
    }
}
