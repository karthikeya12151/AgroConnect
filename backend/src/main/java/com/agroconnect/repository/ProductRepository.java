package com.agroconnect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.agroconnect.entity.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByFarmerId(Long farmerId);

    List<Product> findByStatus(String status);

    List<Product> findByCategoryIgnoreCaseAndStatus(
            String category, String status);

    List<Product> findByLocationContainingIgnoreCaseAndStatus(
            String location, String status);
}