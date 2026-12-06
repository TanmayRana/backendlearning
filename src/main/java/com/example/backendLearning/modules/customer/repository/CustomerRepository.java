package com.example.backendLearning.modules.customer.repository;

import com.example.backendLearning.modules.customer.dto.CustomerResponseCallFull;
import com.example.backendLearning.modules.customer.entity.Customer;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long>, JpaSpecificationExecutor<Customer> {

    @Query("SELECT new com.example.backendLearning.modules.customer.dto.CustomerResponseCallFull(c.id, c.firstName, c.lastName, c.email) FROM Customer c ORDER BY c.id ASC")
    List<CustomerResponseCallFull> findAllCustomerRes();

    Optional<Customer> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    // Keyset / Cursor pagination query: fetch records where ID > cursorId ordered by ID ASC
    @Query("SELECT c FROM Customer c WHERE (:cursorId IS NULL OR c.id > :cursorId) ORDER BY c.id ASC")
    List<Customer> findNextCustomersByCursor(@Param("cursorId") Long cursorId, Pageable pageable);

    // Infinite scroll query: fetch records where ID > cursorId, ordered by ID ASC
    @Query("SELECT c FROM Customer c WHERE (:afterId IS NULL OR c.id > :afterId) ORDER BY c.id ASC")
    List<Customer> findCustomersForScroll(@Param("afterId") Long afterId, Pageable pageable);
}
