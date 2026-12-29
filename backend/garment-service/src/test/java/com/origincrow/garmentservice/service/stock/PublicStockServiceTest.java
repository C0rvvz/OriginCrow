package com.origincrow.garmentservice.service.stock;

import com.origincrow.garmentservice.dto.PublicStockResponse;
import com.origincrow.garmentservice.entity.GarmentUnit;
import com.origincrow.garmentservice.repository.GarmentUnitRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublicStockServiceTest {

    @Mock
    private GarmentUnitRepository garmentUnitRepository;

    @InjectMocks
    private PublicStockService publicStockService;

    @Test
    @DisplayName("Agrupa el stock por producto y ordena las tallas de menor a mayor")
    void getStockShouldGroupByProductAndSize() {
        when(garmentUnitRepository.findByEstadoComercialAndEstadoProduccionAndUbicacionActualInOrderByNumeroEdicionAsc(
                eq("DISPONIBLE"), eq("APROBADA"), any()))
                .thenReturn(List.of(
                        unit(1L, 10L, "XL", 1),
                        unit(2L, 10L, "S", 2),
                        unit(3L, 10L, "s", 3),
                        unit(4L, 20L, null, 1)
                ));

        List<PublicStockResponse> stock = publicStockService.getStock(null);

        assertThat(stock).hasSize(2);
        PublicStockResponse hoodie = stock.get(0);
        assertThat(hoodie.productId()).isEqualTo(10L);
        assertThat(hoodie.disponibles()).isEqualTo(3);
        assertThat(hoodie.tallas()).extracting(PublicStockResponse.Talla::talla).containsExactly("S", "XL");
        assertThat(hoodie.tallas().get(0).unidades()).extracting(PublicStockResponse.Unidad::id).containsExactly(2L, 3L);

        PublicStockResponse gorra = stock.get(1);
        assertThat(gorra.tallas()).extracting(PublicStockResponse.Talla::talla).containsExactly("UNICA");
    }

    @Test
    @DisplayName("Solo pide prendas aprobadas, disponibles y en bodega o venta online")
    void getStockShouldOnlyAskForSellableUnits() {
        when(garmentUnitRepository.findByEstadoComercialAndEstadoProduccionAndUbicacionActualInOrderByNumeroEdicionAsc(
                eq("DISPONIBLE"), eq("APROBADA"), eq(List.of("BODEGA", "VENTA_ONLINE"))))
                .thenReturn(List.of());

        assertThat(publicStockService.getStock(5L)).isEmpty();

        verify(garmentUnitRepository).findByEstadoComercialAndEstadoProduccionAndUbicacionActualInOrderByNumeroEdicionAsc(
                "DISPONIBLE", "APROBADA", List.of("BODEGA", "VENTA_ONLINE"));
    }

    @Test
    @DisplayName("Filtra por producto cuando se pide uno")
    void getStockShouldFilterByProduct() {
        when(garmentUnitRepository.findByEstadoComercialAndEstadoProduccionAndUbicacionActualInOrderByNumeroEdicionAsc(
                any(), any(), any()))
                .thenReturn(List.of(unit(1L, 10L, "M", 1), unit(2L, 20L, "M", 1)));

        List<PublicStockResponse> stock = publicStockService.getStock(20L);

        assertThat(stock).hasSize(1);
        assertThat(stock.get(0).productId()).isEqualTo(20L);
    }

    private static GarmentUnit unit(Long id, Long productId, String talla, int edicion) {
        GarmentUnit unit = new GarmentUnit();
        unit.setId(id);
        unit.setProductId(productId);
        unit.setTalla(talla);
        unit.setNumeroEdicion(edicion);
        return unit;
    }
}
