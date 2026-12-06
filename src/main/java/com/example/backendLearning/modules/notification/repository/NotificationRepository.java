package com.example.backendLearning.modules.notification.repository;

import com.example.backendLearning.modules.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
public interface NotificationRepository extends JpaRepository<Notification, Long>, JpaSpecificationExecutor<Notification> {

    @EntityGraph(attributePaths = {"customer"})
    Optional<Notification> findById(Long id);

    @EntityGraph(attributePaths = {"customer"})
    @Override
    Page<Notification> findAll(Specification<Notification> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"customer"})
    @Override
    Page<Notification> findAll(Pageable pageable);

    // Keyset cursor query with customer eager join to avoid N+1 queries
    @Query("SELECT n FROM Notification n JOIN FETCH n.customer WHERE (:cursorId IS NULL OR n.id > :cursorId) ORDER BY n.id ASC")
    List<Notification> findNextNotificationsByCursor(@Param("cursorId") Long cursorId, Pageable pageable);
}
