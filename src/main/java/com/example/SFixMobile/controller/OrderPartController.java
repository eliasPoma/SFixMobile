package com.example.SFixMobile.controller;

import com.example.SFixMobile.model.InventoryMovement;
import com.example.SFixMobile.model.OrderPart;
import com.example.SFixMobile.model.ServiceOrder;
import com.example.SFixMobile.model.SparePart;
import com.example.SFixMobile.repository.InventoryMovementRepository;
import com.example.SFixMobile.repository.OrderPartRepository;
import com.example.SFixMobile.repository.ServiceOrderRepository;
import com.example.SFixMobile.repository.SparePartRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/ordenes/{orderId}/repuestos")
public class OrderPartController {
    private final OrderPartRepository assignments;
    private final ServiceOrderRepository orders;
    private final SparePartRepository parts;
    private final InventoryMovementRepository movements;

    public OrderPartController(
        OrderPartRepository assignments,
        ServiceOrderRepository orders,
        SparePartRepository parts,
        InventoryMovementRepository movements
    ) {
        this.assignments = assignments;
        this.orders = orders;
        this.parts = parts;
        this.movements = movements;
    }

    @GetMapping
    public List<OrderPartResponse> all(@PathVariable Long orderId) {
        requireOrder(orderId);
        return assignments.findAllByOrdenId(orderId).stream()
            .map(OrderPartController::toResponse)
            .toList();
    }

    @PostMapping
    @Transactional
    public OrderPartResponse assign(
        @PathVariable Long orderId,
        @RequestBody AssignmentRequest request,
        Authentication authentication
    ) {
        if (request.repuestoId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un repuesto");
        }
        if (request.cantidad() == null || request.cantidad() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad debe ser mayor que cero");
        }
        ServiceOrder order = requireOrder(orderId);
        ensureNotDelivered(order);
        SparePart part = parts.findByIdForUpdate(request.repuestoId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repuesto no encontrado"));
        if (part.getStockActual() < request.cantidad()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No hay suficiente stock para esta cantidad");
        }

        OrderPart assignment = assignments.findByOrdenIdAndRepuestoId(orderId, part.getId())
            .orElseGet(OrderPart::new);
        assignment.setOrden(order);
        assignment.setRepuesto(part);
        assignment.setCantidad(assignment.getCantidad() == null
            ? request.cantidad()
            : assignment.getCantidad() + request.cantidad());
        assignment.setPrecioUnitario(part.getPrecioVenta() == null ? BigDecimal.ZERO : part.getPrecioVenta());
        int stockAnterior = part.getStockActual();
        part.setStockActual(stockAnterior - request.cantidad());
        assignment = assignments.save(assignment);
        recordMovement(part, "ASIGNACION_ORDEN", request.cantidad(), stockAnterior, part.getStockActual(),
            "Asignado a orden " + order.getCodigoTicket(), authentication);
        recalculatePartsTotal(order);
        return toResponse(assignment);
    }

    @DeleteMapping("/{assignmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void remove(@PathVariable Long orderId, @PathVariable Long assignmentId, Authentication authentication) {
        ServiceOrder order = requireOrder(orderId);
        ensureNotDelivered(order);
        OrderPart assignment = assignments.findByIdAndOrdenId(assignmentId, orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repuesto asignado no encontrado"));
        SparePart part = parts.findByIdForUpdate(assignment.getRepuesto().getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repuesto no encontrado"));
        int stockAnterior = part.getStockActual();
        part.setStockActual(stockAnterior + assignment.getCantidad());
        recordMovement(part, "DEVOLUCION_ORDEN", assignment.getCantidad(), stockAnterior, part.getStockActual(),
            "Retirado de orden " + order.getCodigoTicket(), authentication);
        assignments.delete(assignment);
        recalculatePartsTotal(order);
    }

    private void recordMovement(
        SparePart part,
        String tipo,
        int cantidad,
        int stockAnterior,
        int stockNuevo,
        String motivo,
        Authentication authentication
    ) {
        InventoryMovement movement = new InventoryMovement();
        movement.setRepuestoId(part.getId());
        movement.setCodigoRepuesto(part.getCodigo());
        movement.setNombreRepuesto(part.getNombre());
        movement.setTipoMovimiento(tipo);
        movement.setCantidad(cantidad);
        movement.setStockAnterior(stockAnterior);
        movement.setStockNuevo(stockNuevo);
        movement.setMotivo(motivo);
        movement.setUsuario(authentication != null ? authentication.getName() : "sistema");
        movement.setFecha(LocalDateTime.now());
        movements.save(movement);
    }

    private ServiceOrder requireOrder(Long orderId) {
        return orders.findById(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Orden no encontrada"));
    }

    private static void ensureNotDelivered(ServiceOrder order) {
        if ("ENTREGADO".equals(order.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se pueden modificar repuestos de una orden entregada");
        }
    }

    private void recalculatePartsTotal(ServiceOrder order) {
        BigDecimal partsTotal = assignments.findAllByOrdenId(order.getId()).stream()
            .map(item -> item.getPrecioUnitario().multiply(BigDecimal.valueOf(item.getCantidad())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setCostoRepuestos(partsTotal);
        order.setCostoTotal(order.getCostoManoObra().add(partsTotal));
        orders.save(order);
    }

    private static OrderPartResponse toResponse(OrderPart assignment) {
        SparePart part = assignment.getRepuesto();
        BigDecimal subtotal = assignment.getPrecioUnitario()
            .multiply(BigDecimal.valueOf(assignment.getCantidad()));
        return new OrderPartResponse(
            assignment.getId(),
            part.getId(),
            part.getCodigo(),
            part.getNombre(),
            assignment.getCantidad(),
            assignment.getPrecioUnitario(),
            subtotal
        );
    }

    public record AssignmentRequest(Long repuestoId, Integer cantidad) {}

    public record OrderPartResponse(
        Long id,
        Long repuestoId,
        String codigo,
        String nombre,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal
    ) {}
}
