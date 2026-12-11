package com.example.SFixMobile.repository;

import com.example.SFixMobile.model.OrderPart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface OrderPartRepository extends JpaRepository<OrderPart, Long> {
    List<OrderPart> findAllByOrdenId(Long orderId);
    Optional<OrderPart> findByOrdenIdAndRepuestoId(Long orderId, Long sparePartId);
    Optional<OrderPart> findByIdAndOrdenId(Long id, Long orderId);

    @Query("select op.repuesto.id, coalesce(sum(op.cantidad), 0) from OrderPart op group by op.repuesto.id")
    List<Object[]> findTotalUsageBySparePart();
}
