package com.example.SFixMobile.repository;

import com.example.SFixMobile.model.InventoryMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
    List<InventoryMovement> findTop100ByOrderByFechaDesc();
    List<InventoryMovement> findTop50ByRepuestoIdOrderByFechaDesc(Long repuestoId);
}
