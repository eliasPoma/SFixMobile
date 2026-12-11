package com.example.SFixMobile.repository;

import com.example.SFixMobile.model.SparePart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface SparePartRepository extends JpaRepository<SparePart, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select part from SparePart part where part.id = :id")
    Optional<SparePart> findByIdForUpdate(@Param("id") Long id);
}
