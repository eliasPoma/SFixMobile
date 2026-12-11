package com.example.SFixMobile.config;

import com.example.SFixMobile.model.SparePart;
import com.example.SFixMobile.model.SparePartCategory;
import com.example.SFixMobile.repository.SparePartCategoryRepository;
import com.example.SFixMobile.repository.SparePartRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class SparePartCategoryInitializer implements ApplicationRunner {
    private static final List<String> DEFAULT_CATEGORIES = List.of(
        "Pantallas",
        "Baterías",
        "Conectores",
        "Microsoldadura",
        "Accesorios"
    );

    private final SparePartCategoryRepository categoryRepository;
    private final SparePartRepository sparePartRepository;

    public SparePartCategoryInitializer(
        SparePartCategoryRepository categoryRepository,
        SparePartRepository sparePartRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.sparePartRepository = sparePartRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (categoryRepository.count() == 0) {
            for (String name : DEFAULT_CATEGORIES) {
                SparePartCategory category = new SparePartCategory();
                category.setNombre(name);
                categoryRepository.save(category);
            }
        }

        List<SparePart> parts = sparePartRepository.findAll();
        for (SparePart part : parts) {
            if (part.getCategoriaEntity() != null) {
                if (part.getCategoria() == null || !part.getCategoria().equals(part.getCategoriaEntity().getNombre())) {
                    part.setCategoria(part.getCategoriaEntity().getNombre());
                    sparePartRepository.save(part);
                }
                continue;
            }

            String rawCategory = part.getCategoria() == null ? "" : part.getCategoria().trim();
            if (rawCategory.isEmpty()) {
                continue;
            }

            SparePartCategory category = categoryRepository.findByNombreIgnoreCase(rawCategory)
                .orElseGet(() -> {
                    SparePartCategory created = new SparePartCategory();
                    created.setNombre(rawCategory);
                    return categoryRepository.save(created);
                });

            part.setCategoriaEntity(category);
            part.setCategoria(category.getNombre());
            sparePartRepository.save(part);
        }
    }
}
