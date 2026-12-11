package com.example.SFixMobile.repository;

import com.example.SFixMobile.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findAllByFechaCobroBetween(LocalDateTime start, LocalDateTime end);
    Optional<Payment> findByCodigoTicket(String codigoTicket);
    Optional<Payment> findByReferenciaExterna(String referenciaExterna);
}
