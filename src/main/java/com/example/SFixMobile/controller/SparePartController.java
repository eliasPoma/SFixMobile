package com.example.SFixMobile.controller;

import com.example.SFixMobile.model.InventoryMovement;
import com.example.SFixMobile.model.SparePart;
import com.example.SFixMobile.model.SparePartCategory;
import com.example.SFixMobile.repository.InventoryMovementRepository;
import com.example.SFixMobile.repository.OrderPartRepository;
import com.example.SFixMobile.repository.SparePartCategoryRepository;
import com.example.SFixMobile.repository.SparePartRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/repuestos")
public class SparePartController {
    private final SparePartRepository repository;
    private final SparePartCategoryRepository categoryRepository;
    private final OrderPartRepository orderPartRepository;
    private final InventoryMovementRepository movementRepository;

    public SparePartController(
        SparePartRepository repository,
        SparePartCategoryRepository categoryRepository,
        OrderPartRepository orderPartRepository,
        InventoryMovementRepository movementRepository
    ) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
        this.orderPartRepository = orderPartRepository;
        this.movementRepository = movementRepository;
    }

    @GetMapping
    public List<SparePartResponse> all(
        @RequestParam(required = false) Long categoriaId,
        Authentication authentication
    ) {
        boolean includePurchasePrice = canManageInventory(authentication);
        Map<Long, Long> usageByPart = buildUsageMap();

        return repository.findAll().stream()
            .filter(part -> categoriaId == null
                || (part.getCategoriaEntity() != null && categoriaId.equals(part.getCategoriaEntity().getId())))
            .map(part -> toResponse(part, includePurchasePrice, usageByPart.getOrDefault(part.getId(), 0L)))
            .toList();
    }

    @GetMapping("/categorias")
    public List<SparePartCategory> allCategories() {
        return categoryRepository.findAllByOrderByNombreAsc();
    }

    @PostMapping("/categorias")
    @ResponseStatus(HttpStatus.CREATED)
    public SparePartCategory createCategory(@RequestBody CategoryRequest request) {
        String name = request == null || request.nombre() == null ? "" : request.nombre().trim();
        if (name.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre de la categoría es obligatorio");
        }
        String normalized = normalizeText(name);
        if (normalized.equals("mas usados") || normalized.equals("los mas usados")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "\"Más usados\" es una vista automática del sistema y no puede registrarse como categoría"
            );
        }
        if (categoryRepository.findByNombreIgnoreCase(name).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre");
        }

        SparePartCategory category = new SparePartCategory();
        category.setNombre(name);
        if (request.descripcion() != null && !request.descripcion().isBlank()) {
            category.setDescripcion(request.descripcion().trim());
        }
        return categoryRepository.save(category);
    }

    @GetMapping("/movimientos")
    public List<InventoryMovement> movements(@RequestParam(required = false) Long repuestoId) {
        if (repuestoId != null) {
            return movementRepository.findTop50ByRepuestoIdOrderByFechaDesc(repuestoId);
        }
        return movementRepository.findTop100ByOrderByFechaDesc();
    }

    @PostMapping
    @Transactional
    public SparePartResponse create(@RequestBody CreateSparePartRequest request, Authentication authentication) {
        SparePartCategory category = resolveCategory(request.categoriaId(), request.categoria());

        SparePart part = new SparePart();
        part.setCodigo(request.codigo());
        part.setNombre(request.nombre());
        part.setCategoriaEntity(category);
        part.setCategoria(category.getNombre());
        part.setMarcaCompatible(request.marcaCompatible());
        part.setPrecioCompra(request.precioCompra());
        part.setPrecioVenta(request.precioVenta());
        int initialStock = Math.max(0, request.stockActual() == null ? 0 : request.stockActual());
        part.setStockActual(initialStock);
        part.setStockMinimo(Math.max(0, request.stockMinimo() == null ? 0 : request.stockMinimo()));

        SparePart saved = repository.save(part);
        if (initialStock > 0) {
            recordMovement(saved, "ENTRADA", initialStock, 0, initialStock, "Stock inicial al registrar repuesto", authentication);
        }
        return toResponse(saved, canManageInventory(authentication), 0L);
    }

    @PutMapping("/{id}")
    @Transactional
    public SparePartResponse update(
        @PathVariable Long id,
        @RequestBody CreateSparePartRequest request,
        Authentication authentication
    ) {
        SparePart part = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repuesto no encontrado"));
        SparePartCategory category = resolveCategory(request.categoriaId(), request.categoria());

        int previousStock = part.getStockActual();
        if (request.codigo() != null && !request.codigo().isBlank()) {
            part.setCodigo(request.codigo().trim());
        }
        if (request.nombre() != null && !request.nombre().isBlank()) {
            part.setNombre(request.nombre().trim());
        }
        part.setCategoriaEntity(category);
        part.setCategoria(category.getNombre());
        if (request.marcaCompatible() != null) {
            part.setMarcaCompatible(request.marcaCompatible().trim());
        }
        if (request.precioCompra() != null) {
            part.setPrecioCompra(request.precioCompra());
        }
        if (request.precioVenta() != null) {
            part.setPrecioVenta(request.precioVenta());
        }
        if (request.stockMinimo() != null) {
            part.setStockMinimo(Math.max(0, request.stockMinimo()));
        }
        if (request.stockActual() != null) {
            int nextStock = Math.max(0, request.stockActual());
            part.setStockActual(nextStock);
            if (nextStock != previousStock) {
                int diff = nextStock - previousStock;
                recordMovement(
                    part,
                    diff > 0 ? "ENTRADA" : "SALIDA",
                    Math.abs(diff),
                    previousStock,
                    nextStock,
                    "Actualización manual desde edición de repuesto",
                    authentication
                );
            }
        }

        SparePart saved = repository.save(part);
        long usage = buildUsageMap().getOrDefault(saved.getId(), 0L);
        return toResponse(saved, canManageInventory(authentication), usage);
    }

    @PatchMapping("/{id}/stock")
    @Transactional
    public SparePartResponse adjustStock(
        @PathVariable Long id,
        @RequestParam int delta,
        @RequestParam(required = false) String motivo,
        Authentication authentication
    ) {
        SparePart part = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repuesto no encontrado"));
        int previousStock = part.getStockActual();
        int nextStock = Math.max(0, previousStock + delta);
        part.setStockActual(nextStock);
        SparePart saved = repository.save(part);

        if (nextStock != previousStock) {
            String reason = motivo != null && !motivo.isBlank()
                ? motivo.trim()
                : (delta > 0 ? "Ingreso rápido de stock" : "Salida rápida de stock");
            recordMovement(
                saved,
                delta > 0 ? "ENTRADA" : "SALIDA",
                Math.abs(nextStock - previousStock),
                previousStock,
                nextStock,
                reason,
                authentication
            );
        }

        long usage = buildUsageMap().getOrDefault(saved.getId(), 0L);
        return toResponse(saved, canManageInventory(authentication), usage);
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
        movementRepository.save(movement);
    }

    private SparePartCategory resolveCategory(Long categoriaId, String categoriaNombre) {
        if (categoriaId != null) {
            return categoryRepository.findById(categoriaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Categoría no encontrada"));
        }
        String name = categoriaNombre == null ? "" : categoriaNombre.trim();
        if (name.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe seleccionar una categoría válida");
        }
        return categoryRepository.findByNombreIgnoreCase(name)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Categoría no encontrada"));
    }

    private Map<Long, Long> buildUsageMap() {
        Map<Long, Long> usage = new HashMap<>();
        for (Object[] row : orderPartRepository.findTotalUsageBySparePart()) {
            if (row[0] != null && row[1] != null) {
                usage.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
            }
        }
        return usage;
    }

    private static String normalizeText(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "")
            .toLowerCase(Locale.ROOT)
            .replaceAll("\\s+", " ")
            .trim();
    }

    private static boolean canManageInventory(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(authority ->
            authority.getAuthority().equals("ROLE_ADMINISTRADOR")
                || authority.getAuthority().equals("INVENTORY_ADMIN")
        );
    }

    private static SparePartResponse toResponse(SparePart part, boolean includePurchasePrice, long totalUsage) {
        SparePartCategory category = part.getCategoriaEntity();
        Long categoriaId = category != null ? category.getId() : null;
        String categoriaNombre = category != null ? category.getNombre() : part.getCategoria();

        return new SparePartResponse(
            part.getId(),
            part.getCodigo(),
            part.getNombre(),
            categoriaId,
            categoriaNombre,
            part.getMarcaCompatible(),
            includePurchasePrice ? part.getPrecioCompra() : null,
            part.getPrecioVenta(),
            part.getStockActual(),
            part.getStockMinimo(),
            totalUsage
        );
    }

    public record CategoryRequest(String nombre, String descripcion) {}

    public record CreateSparePartRequest(
        String codigo,
        String nombre,
        Long categoriaId,
        String categoria,
        String marcaCompatible,
        BigDecimal precioCompra,
        BigDecimal precioVenta,
        Integer stockActual,
        Integer stockMinimo
    ) {}

    public record SparePartResponse(
        Long id,
        String codigo,
        String nombre,
        Long categoriaId,
        String categoria,
        String marcaCompatible,
        BigDecimal precioCompra,
        BigDecimal precioVenta,
        Integer stockActual,
        Integer stockMinimo,
        Long usosTotales
    ) {}
}
