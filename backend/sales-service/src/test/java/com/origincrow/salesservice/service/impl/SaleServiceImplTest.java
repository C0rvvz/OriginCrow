package com.origincrow.salesservice.service.impl;

import com.origincrow.salesservice.client.GarmentClient;
import com.origincrow.salesservice.dto.SaleRequest;
import com.origincrow.salesservice.dto.SaleResponse;
import com.origincrow.salesservice.entity.Sale;
import com.origincrow.salesservice.exception.BusinessException;
import com.origincrow.salesservice.exception.ResourceNotFoundException;
import com.origincrow.salesservice.repository.SaleRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SaleServiceImplTest {

    @Mock
    private SaleRepository saleRepository;

    @Mock
    private GarmentClient garmentClient;

    @InjectMocks
    private SaleServiceImpl saleService;

    @Test
    @DisplayName("Debe crear una venta correctamente")
    void createSaleShouldSaveSaleCorrectly() {
        SaleRequest request = buildRequest();
        Sale savedSale = buildSale();

        when(saleRepository.save(any(Sale.class))).thenReturn(savedSale);

        SaleResponse response = saleService.createSale(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getGarmentUnitId()).isEqualTo(1L);
        assertThat(response.getCustomerId()).isEqualTo(1L);
        assertThat(response.getCanalVenta()).isEqualTo("TIENDA_FISICA");
        assertThat(response.getMetodoPago()).isEqualTo("EFECTIVO");
        assertThat(response.getEstadoPago()).isEqualTo("APROBADO");
        assertThat(response.getTotal()).isEqualByComparingTo(BigDecimal.valueOf(120000));
        assertThat(response.getObservacion()).isEqualTo("Venta realizada en tienda física");

        verify(saleRepository).save(any(Sale.class));
        verify(garmentClient).markAsSold(1L, "TIENDA_FISICA");
    }

    @Test
    @DisplayName("Debe listar todas las ventas")
    void getAllSalesShouldReturnSales() {
        when(saleRepository.findAll()).thenReturn(List.of(buildSale()));

        List<SaleResponse> response = saleService.getAllSales();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getId()).isEqualTo(1L);
        assertThat(response.get(0).getEstadoPago()).isEqualTo("APROBADO");

        verify(saleRepository).findAll();
    }

    @Test
    @DisplayName("Debe buscar una venta por ID")
    void getSaleByIdShouldReturnSale() {
        Sale sale = buildSale();

        when(saleRepository.findById(1L)).thenReturn(Optional.of(sale));

        SaleResponse response = saleService.getSaleById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEstadoPago()).isEqualTo("APROBADO");
        assertThat(response.getTotal()).isEqualByComparingTo(BigDecimal.valueOf(120000));

        verify(saleRepository).findById(1L);
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando la venta no existe")
    void getSaleByIdShouldThrowExceptionWhenSaleDoesNotExist() {
        when(saleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> saleService.getSaleById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Venta no encontrada");

        verify(saleRepository).findById(99L);
    }

    @Test
    @DisplayName("Debe listar ventas por garmentUnitId")
    void getSalesByGarmentUnitShouldReturnSales() {
        when(saleRepository.findByGarmentUnitId(1L)).thenReturn(List.of(buildSale()));

        List<SaleResponse> response = saleService.getSalesByGarmentUnit(1L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getGarmentUnitId()).isEqualTo(1L);

        verify(saleRepository).findByGarmentUnitId(1L);
    }

    @Test
    @DisplayName("Debe listar ventas por customerId")
    void getSalesByCustomerShouldReturnSales() {
        when(saleRepository.findByCustomerId(1L)).thenReturn(List.of(buildSale()));

        List<SaleResponse> response = saleService.getSalesByCustomer(1L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getCustomerId()).isEqualTo(1L);

        verify(saleRepository).findByCustomerId(1L);
    }

    @Test
    @DisplayName("Debe listar ventas por canal de venta")
    void getSalesByCanalVentaShouldReturnSales() {
        when(saleRepository.findByCanalVenta("TIENDA_FISICA")).thenReturn(List.of(buildSale()));

        List<SaleResponse> response = saleService.getSalesByCanalVenta("TIENDA_FISICA");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getCanalVenta()).isEqualTo("TIENDA_FISICA");

        verify(saleRepository).findByCanalVenta("TIENDA_FISICA");
    }

    @Test
    @DisplayName("Debe listar ventas por estado de pago")
    void getSalesByEstadoPagoShouldReturnSales() {
        when(saleRepository.findByEstadoPago("APROBADO")).thenReturn(List.of(buildSale()));

        List<SaleResponse> response = saleService.getSalesByEstadoPago("APROBADO");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getEstadoPago()).isEqualTo("APROBADO");

        verify(saleRepository).findByEstadoPago("APROBADO");
    }

    @Test
    @DisplayName("Guarda el vendedor y normaliza canal y método de pago")
    void createSaleStoresSellerAndNormalizes() {
        SaleRequest request = buildRequest();
        request.setCanalVenta(" tienda_fisica ");
        request.setMetodoPago("efectivo");
        request.setVendedorId(9L);
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SaleResponse response = saleService.createSale(request);

        assertThat(response.getVendedorId()).isEqualTo(9L);
        assertThat(response.getCanalVenta()).isEqualTo("TIENDA_FISICA");
        assertThat(response.getMetodoPago()).isEqualTo("EFECTIVO");
    }

    @Test
    @DisplayName("Rechaza pago no aprobado, canal desconocido y total en cero sin tocar la prenda")
    void createSaleValidatesRequest() {
        SaleRequest pending = buildRequest();
        pending.setEstadoPago("PENDIENTE");
        assertThatThrownBy(() -> saleService.createSale(pending))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("APROBADO");

        SaleRequest badChannel = buildRequest();
        badChannel.setCanalVenta("TRUEQUE");
        assertThatThrownBy(() -> saleService.createSale(badChannel))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Canal de venta no válido");

        SaleRequest zero = buildRequest();
        zero.setTotal(BigDecimal.ZERO);
        assertThatThrownBy(() -> saleService.createSale(zero))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("mayor a cero");

        verify(garmentClient, never()).markAsSold(anyLong(), anyString());
    }

    @Test
    @DisplayName("Si la prenda no se puede vender, no registra la venta")
    void createSaleStopsWhenGarmentNotSellable() {
        SaleRequest request = buildRequest();
        when(garmentClient.markAsSold(1L, "TIENDA_FISICA"))
                .thenThrow(new BusinessException("La prenda ya fue vendida"));

        assertThatThrownBy(() -> saleService.createSale(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("La prenda ya fue vendida");

        verify(saleRepository, never()).save(any(Sale.class));
    }

    @Test
    @DisplayName("Si falla al guardar la venta, libera la prenda")
    void createSaleReleasesGarmentWhenSaveFails() {
        SaleRequest request = buildRequest();
        when(saleRepository.save(any(Sale.class))).thenThrow(new IllegalStateException("BD caída"));

        assertThatThrownBy(() -> saleService.createSale(request))
                .isInstanceOf(IllegalStateException.class);

        verify(garmentClient).releaseSale(1L, "TIENDA_FISICA");
    }

    private SaleRequest buildRequest() {
        SaleRequest request = new SaleRequest();
        request.setGarmentUnitId(1L);
        request.setCustomerId(1L);
        request.setCanalVenta("TIENDA_FISICA");
        request.setMetodoPago("EFECTIVO");
        request.setEstadoPago("APROBADO");
        request.setTotal(BigDecimal.valueOf(120000));
        request.setObservacion("Venta realizada en tienda física");
        return request;
    }

    private Sale buildSale() {
        Sale sale = new Sale();
        sale.setId(1L);
        sale.setGarmentUnitId(1L);
        sale.setCustomerId(1L);
        sale.setCanalVenta("TIENDA_FISICA");
        sale.setMetodoPago("EFECTIVO");
        sale.setEstadoPago("APROBADO");
        sale.setTotal(BigDecimal.valueOf(120000));
        sale.setFechaVenta(LocalDateTime.now());
        sale.setObservacion("Venta realizada en tienda física");
        return sale;
    }
}