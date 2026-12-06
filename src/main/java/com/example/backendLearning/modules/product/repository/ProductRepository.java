package com.example.backendLearning.modules.product.repository;

import com.example.backendLearning.modules.product.entity.Product;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    // Keyset / Cursor pagination query: fetch products where ID > cursorId ordered by ID ASC
    @Query("SELECT p FROM Product p WHERE (:cursorId IS NULL OR p.id > :cursorId) ORDER BY p.id ASC")
    List<Product> findNextProductsByCursor(@Param("cursorId") Long cursorId, Pageable pageable);
}
