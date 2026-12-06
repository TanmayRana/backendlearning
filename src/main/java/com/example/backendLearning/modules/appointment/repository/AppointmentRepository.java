package com.example.backendLearning.modules.appointment.repository;

import com.example.backendLearning.modules.appointment.entity.Appointment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

    // Using @EntityGraph to fetch customer relationship eagerly in single query, preventing N+1 problems
    @Override
    @EntityGraph(attributePaths = {"customer"})
    Optional<Appointment> findById(Long id);

    @Override
    @EntityGraph(attributePaths = {"customer"})
    Page<Appointment> findAll(Specification<Appointment> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"customer"})
    Page<Appointment> findAll(Pageable pageable);

    // Keyset / Cursor pagination with customer join fetch to eliminate N+1 queries
    @Query("SELECT a FROM Appointment a JOIN FETCH a.customer WHERE (:cursorId IS NULL OR a.id > :cursorId) ORDER BY a.id ASC")
    List<Appointment> findNextAppointmentsByCursor(@Param("cursorId") Long cursorId, Pageable pageable);
}
