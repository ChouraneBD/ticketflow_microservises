package com.ticketflow.eventservice.service;

import com.ticketflow.eventservice.dto.request.CategoryRequest;
import com.ticketflow.eventservice.entities.Category;
import com.ticketflow.eventservice.exceptions.BusinessException;
import com.ticketflow.eventservice.exceptions.ResourceNotFoundException;
import com.ticketflow.eventservice.repos.CategoryRepo;
import com.ticketflow.eventservice.repos.EventRepo;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepo categoryRepo;
    private final EventRepo eventRepo;

    public CategoryService(CategoryRepo categoryRepo, EventRepo eventRepo) {
        this.categoryRepo = categoryRepo;
        this.eventRepo = eventRepo;
    }

    @Transactional(readOnly = true)
    public List<Category> list() {
        return categoryRepo.findAll();
    }

    @Transactional(readOnly = true)
    public Category get(Long id) {
        return categoryRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    public Category create(CategoryRequest request) {
        return categoryRepo.save(new Category(request.name().trim(), request.description()));
    }

    public Category update(Long id, CategoryRequest request) {
        Category category = get(id);
        category.update(request.name().trim(), request.description());
        return category;
    }

    public void delete(Long id) {
        Category category = get(id);
        if (eventRepo.existsByCategoryId(id)) {
            throw new BusinessException("A category used by an event cannot be deleted");
        }
        categoryRepo.delete(category);
    }
}
