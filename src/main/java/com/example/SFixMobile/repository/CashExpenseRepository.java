package com.example.SFixMobile.repository;

import com.example.SFixMobile.model.CashExpense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CashExpenseRepository extends JpaRepository<CashExpense, Long> {
    List<CashExpense> findAllByOrderByFechaEgresoDesc();
}
