package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupCategoryRepository extends JpaRepository<GroupCategory, Long> {}
