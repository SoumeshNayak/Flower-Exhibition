package com.flower.exhibition.server;

import com.flower.exhibition.entity.Category;
import com.flower.exhibition.entity.Entry;
import com.flower.exhibition.repository.CategoryRepository;
import com.flower.exhibition.repository.EntryRepository;
import com.flower.exhibition.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminTokenService {

    private final EntryRepository entryRepo;
    private final ReviewRepository reviewRepo;
    private final CategoryRepository categoryRepo;

    @Transactional
    public void deleteToken(String token) {
        Entry entry = entryRepo.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token not found"));
        reviewRepo.deleteByEntryId(entry.getId());
        entryRepo.delete(entry);
    }

    public record TokenView(String token, List<AdminService.CategoryRef> categories) {}

    @Transactional
    public TokenView setCategories(String token, List<Long> categoryIds) {
        Entry entry = entryRepo.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token not found"));

        Set<Long> ids = new HashSet<>(categoryIds);
        List<Category> categories = categoryRepo.findAllById(ids);
        if (categories.size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown category");
        }

        entry.setCategories(new HashSet<>(categories));
        List<AdminService.CategoryRef> refs = categories.stream()
                .sorted(Comparator.comparing(Category::getClassCode).thenComparing(Category::getSubCode))
                .map(c -> new AdminService.CategoryRef(c.getId(), c.getClassCode(), c.getSubCode(), c.getSubName()))
                .toList();
        return new TokenView(entry.getToken(), refs);
    }
}
