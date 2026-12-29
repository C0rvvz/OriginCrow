package com.origincrow.garmentservice.service.stock;

import com.origincrow.garmentservice.dto.PublicStockResponse;
import com.origincrow.garmentservice.entity.GarmentUnit;
import com.origincrow.garmentservice.repository.GarmentUnitRepository;
import com.origincrow.garmentservice.service.GarmentStates;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Calcula el stock público: prendas aprobadas en calidad, DISPONIBLES y en BODEGA o VENTA_ONLINE,
 * que son las mismas que la tienda online deja reservar.
 */
@Service
@RequiredArgsConstructor
public class PublicStockService {

    private static final List<String> ONLINE_LOCATIONS = List.of(GarmentStates.BODEGA, GarmentStates.VENTA_ONLINE);

    /** Orden natural de tallas; las desconocidas van al final en orden alfabético. */
    private static final List<String> SIZE_ORDER = List.of("XS", "S", "M", "L", "XL", "XXL", "UNICA", "ÚNICA");

    private final GarmentUnitRepository garmentUnitRepository;

    public List<PublicStockResponse> getStock(Long productId) {
        List<GarmentUnit> units = garmentUnitRepository
                .findByEstadoComercialAndEstadoProduccionAndUbicacionActualInOrderByNumeroEdicionAsc(
                        GarmentStates.DISPONIBLE, GarmentStates.APROBADA, ONLINE_LOCATIONS);

        Map<Long, Map<String, List<PublicStockResponse.Unidad>>> byProduct = new LinkedHashMap<>();

        for (GarmentUnit unit : units) {
            if (productId != null && !productId.equals(unit.getProductId())) {
                continue;
            }
            String talla = unit.getTalla() == null || unit.getTalla().isBlank() ? "UNICA" : unit.getTalla().trim().toUpperCase();
            byProduct
                    .computeIfAbsent(unit.getProductId(), id -> new LinkedHashMap<>())
                    .computeIfAbsent(talla, t -> new ArrayList<>())
                    .add(new PublicStockResponse.Unidad(unit.getId(), unit.getNumeroEdicion()));
        }

        List<PublicStockResponse> response = new ArrayList<>();
        byProduct.forEach((id, tallas) -> {
            List<PublicStockResponse.Talla> lista = tallas.entrySet().stream()
                    .sorted(Comparator.comparing(entry -> sizeRank(entry.getKey())))
                    .map(entry -> new PublicStockResponse.Talla(entry.getKey(), entry.getValue().size(), entry.getValue()))
                    .toList();
            int total = lista.stream().mapToInt(PublicStockResponse.Talla::disponibles).sum();
            response.add(new PublicStockResponse(id, total, lista));
        });

        return response;
    }

    private static String sizeRank(String talla) {
        int index = SIZE_ORDER.indexOf(talla);
        return index >= 0 ? String.format("%02d", index) : "99" + talla;
    }
}
