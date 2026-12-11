package com.example.SFixMobile;

import com.example.SFixMobile.controller.ServiceOrderController;
import com.example.SFixMobile.model.ServiceOrder;
import com.example.SFixMobile.repository.ServiceOrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ServiceOrderControllerTest {
    private final ServiceOrderRepository repository = mock(ServiceOrderRepository.class);
    private final ServiceOrderController controller = new ServiceOrderController(repository);

    @Test
    void directStatusUpdateCannotMarkOrderAsDelivered() {
        ServiceOrder order = new ServiceOrder();
        order.setEstado("REPARADO");
        when(repository.findById(7L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> controller.updateStatus(7L, "ENTREGADO")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(repository, never()).save(order);
    }

    @Test
    void deliveredOrderCannotBeChangedBackToAnActiveState() {
        ServiceOrder order = new ServiceOrder();
        order.setEstado("ENTREGADO");
        when(repository.findById(7L)).thenReturn(Optional.of(order));

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> controller.updateStatus(7L, "REPARADO")
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(repository, never()).save(order);
    }

    @Test
    void deviceCatalogIsEmptyWhenThereAreNoOrdersInTheDatabase() {
        when(repository.findAll()).thenReturn(java.util.List.of());

        assertTrue(controller.deviceCatalog().isEmpty());
    }
}
