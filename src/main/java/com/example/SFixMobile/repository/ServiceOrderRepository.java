package com.example.SFixMobile.repository;

import com.example.SFixMobile.model.ServiceOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ServiceOrderRepository extends JpaRepository<ServiceOrder, Long> {
    Optional<ServiceOrder> findByCodigoTicket(String codigoTicket);
    long countByEstado(String estado);
    List<ServiceOrder> findTop5ByOrderByFechaIngresoDesc();
}
