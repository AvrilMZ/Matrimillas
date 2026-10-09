package ar.uba.fi.ingsoft1.product_example.model.activity;

import ar.uba.fi.ingsoft1.product_example.schemas.activity.ActivityDTO;
import java.util.List;

public class ActivityCatalog {

    private ActivityCatalog() {}

    public static final List<ActivityDTO> PREDEFINED = List.of(
            new ActivityDTO.Builder()
                    .name("Cocinar")
                    .description("Preparar la comida del día")
                    .isPredefined(true)
                    .build(),
            new ActivityDTO.Builder()
                    .name("Lavar la ropa")
                    .description("Lavar y secar la ropa del hogar")
                    .isPredefined(true)
                    .build(),
            new ActivityDTO.Builder()
                    .name("Lavar los platos")
                    .description("Lavar y secar la vajilla después de comer")
                    .isPredefined(true)
                    .build(),
            new ActivityDTO.Builder()
                    .name("Ordenar")
                    .description("Ordenar los espacios comunes")
                    .isPredefined(true)
                    .build(),
            new ActivityDTO.Builder()
                    .name("Hacer las compras")
                    .description("Ir al supermercado o almacén")
                    .isPredefined(true)
                    .build(),
            new ActivityDTO.Builder()
                    .name("Limpiar el baño")
                    .description("Limpiar y desinfectar el baño")
                    .isPredefined(true)
                    .build(),
            new ActivityDTO.Builder()
                    .name("Pasar la aspiradora")
                    .description("Aspirar o barrer el piso")
                    .isPredefined(true)
                    .build(),
            new ActivityDTO.Builder()
                    .name("Sacar la basura")
                    .description("Llevar la basura al contenedor")
                    .isPredefined(true)
                    .build());
}
