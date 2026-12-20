package com.flower.exhibition.repository;

import com.flower.exhibition.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByOrderByClassCodeAscSubCodeAsc();
}
