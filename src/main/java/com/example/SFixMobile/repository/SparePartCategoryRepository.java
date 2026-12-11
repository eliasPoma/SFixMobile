package com.example.SFixMobile.repository;

import com.example.SFixMobile.model.SparePartCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SparePartCategoryRepository extends JpaRepository<SparePartCategory, Long> {
    Optional<SparePartCategory> findByNombreIgnoreCase(String nombre);
    List<SparePartCategory> findAllByOrderByNombreAsc();
}
