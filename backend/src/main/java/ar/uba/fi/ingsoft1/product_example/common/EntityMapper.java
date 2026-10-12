package ar.uba.fi.ingsoft1.product_example.common;

public interface EntityMapper<EntityType, OutputDTO> {
    OutputDTO mapToDTO(EntityType entity);
}
