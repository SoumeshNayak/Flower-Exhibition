package com.flower.exhibition.server;

import com.flower.exhibition.entity.Category;
import com.flower.exhibition.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepo;

    public record Option(Long id, String code, String name, String appliesTo) {}
    public record ClassGroup(String classCode, String className, List<Option> options) {}

    @Transactional(readOnly = true)
    public List<ClassGroup> getAll() {
        Map<String, List<Category>> byClass = categoryRepo.findAllByOrderByClassCodeAscSubCodeAsc()
                .stream()
                .collect(Collectors.groupingBy(Category::getClassCode, LinkedHashMap::new, Collectors.toList()));

        return byClass.values().stream()
                .map(list -> new ClassGroup(
                        list.get(0).getClassCode(),
                        list.get(0).getClassName(),
                        list.stream().map(c -> new Option(c.getId(), c.getSubCode(), c.getSubName(), c.getAppliesTo().name())).toList()))
                .toList();
    }
}
