package com.example.SFixMobile.controller;

import com.example.SFixMobile.model.OrderPart;
import com.example.SFixMobile.model.ServiceOrder;
import com.example.SFixMobile.model.SparePart;
import com.example.SFixMobile.repository.OrderPartRepository;
import com.example.SFixMobile.repository.ServiceOrderRepository;
import com.example.SFixMobile.repository.SparePartRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/ordenes")
public class ServiceOrderController {
    private final ServiceOrderRepository repository;
    private final OrderPartRepository orderPartRepository;
    private final SparePartRepository sparePartRepository;

    public ServiceOrderController(ServiceOrderRepository repository) {
        this(repository, null, null);
    }

    @Autowired
    public ServiceOrderController(
        ServiceOrderRepository repository,
        OrderPartRepository orderPartRepository,
        SparePartRepository sparePartRepository
    ) {
        this.repository = repository;
        this.orderPartRepository = orderPartRepository;
        this.sparePartRepository = sparePartRepository;
    }

    @GetMapping
    public List<ServiceOrder> all() {
        return repository.findAll();
    }

    @GetMapping("/catalogo-equipos")
    public List<DeviceCatalogEntry> deviceCatalog() {
        return repository.findAll().stream()
            .filter(order -> order.getMarcaEquipo() != null && !order.getMarcaEquipo().isBlank())
            .filter(order -> order.getModeloEquipo() != null && !order.getModeloEquipo().isBlank())
            .map(order -> new DeviceCatalogEntry(order.getMarcaEquipo(), order.getModeloEquipo()))
            .distinct()
            .sorted(Comparator.comparing(DeviceCatalogEntry::marca, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(DeviceCatalogEntry::modelo, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    @PostMapping
    public ServiceOrder create(@RequestBody ServiceOrder order) {
        order.setId(null);
        long count = repository.count();
        order.setCodigoTicket("OT-" + LocalDate.now().getYear() + "-" + String.format("%03d", count + 1));
        order.setEstado("EN REVISION");
        order.setFechaIngreso(LocalDateTime.now());
        if (order.getCostoManoObra() == null) order.setCostoManoObra(BigDecimal.ZERO);
        if (order.getCostoRepuestos() == null) order.setCostoRepuestos(BigDecimal.ZERO);
        order.setCostoTotal(order.getCostoManoObra().add(order.getCostoRepuestos()));
        return repository.save(order);
    }

    @PutMapping("/{id}")
    @Transactional
    public ServiceOrder update(@PathVariable Long id, @RequestBody ServiceOrder updated) {
        ServiceOrder existing = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Orden no encontrada"));
        if ("ENTREGADO".equals(existing.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede editar una orden que ya fue entregada");
        }
        if (updated.getCliente() != null && !updated.getCliente().isBlank()) {
            existing.setCliente(updated.getCliente().trim());
        }
        if (updated.getProcedencia() != null && !updated.getProcedencia().isBlank()) {
            existing.setProcedencia(updated.getProcedencia().trim());
        }
        if (updated.getMarcaEquipo() != null && !updated.getMarcaEquipo().isBlank()) {
            existing.setMarcaEquipo(updated.getMarcaEquipo().trim());
        }
        if (updated.getModeloEquipo() != null && !updated.getModeloEquipo().isBlank()) {
            existing.setModeloEquipo(updated.getModeloEquipo().trim());
        }
        existing.setImeiSerie(updated.getImeiSerie() == null ? "" : updated.getImeiSerie().trim());
        if (updated.getFallaReportada() != null) {
            existing.setFallaReportada(updated.getFallaReportada().trim());
        }
        if (updated.getDiagnosticoTecnico() != null && !updated.getDiagnosticoTecnico().isBlank()) {
            existing.setDiagnosticoTecnico(updated.getDiagnosticoTecnico().trim());
        }
        if (updated.getCondicionesRecepcion() != null) {
            existing.setCondicionesRecepcion(updated.getCondicionesRecepcion().trim());
        }
        if (updated.getFotoRecepcion() != null) {
            existing.setFotoRecepcion(updated.getFotoRecepcion());
        }
        BigDecimal manoObra = updated.getCostoManoObra() == null ? BigDecimal.ZERO : updated.getCostoManoObra();
        BigDecimal repuestos = updated.getCostoRepuestos() == null ? BigDecimal.ZERO : updated.getCostoRepuestos();
        existing.setCostoManoObra(manoObra);
        existing.setCostoRepuestos(repuestos);
        existing.setCostoTotal(manoObra.add(repuestos));
        return repository.save(existing);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@PathVariable Long id) {
        ServiceOrder existing = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Orden no encontrada"));
        if ("ENTREGADO".equals(existing.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede eliminar una orden ya cobrada y entregada");
        }

        if (orderPartRepository != null) {
            List<OrderPart> assignedParts = orderPartRepository.findAllByOrdenId(id);
            for (OrderPart assignment : assignedParts) {
                if (sparePartRepository != null && assignment.getRepuesto() != null) {
                    SparePart part = sparePartRepository.findByIdForUpdate(assignment.getRepuesto().getId()).orElse(null);
                    if (part != null) {
                        part.setStockActual(part.getStockActual() + assignment.getCantidad());
                        sparePartRepository.save(part);
                    }
                }
            }
            orderPartRepository.deleteAll(assignedParts);
        }

        repository.delete(existing);
    }

    @PatchMapping("/{id}/estado")
    public ServiceOrder updateStatus(@PathVariable Long id, @RequestParam String estado) {
        if (!Set.of("EN REVISION", "REPARADO", "IRREPARABLE").contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado solicitado no es válido");
        }
        ServiceOrder order = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Orden no encontrada"));
        if (order.getEstado().equals("ENTREGADO")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Una orden entregada no puede cambiar de estado");
        }
        order.setEstado(estado);
        return repository.save(order);
    }

    public record DeviceCatalogEntry(String marca, String modelo) {}
}
