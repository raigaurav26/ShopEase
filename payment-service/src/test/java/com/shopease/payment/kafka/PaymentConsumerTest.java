package com.shopease.payment.kafka;

import com.shopease.payment.dto.PaymentRequest;
import com.shopease.payment.event.OrderPlacedEvent;
import com.shopease.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PaymentConsumerTest {

    @Mock
    private PaymentService paymentService;

    @InjectMocks
    private PaymentConsumer paymentConsumer;

    @Test
    void mapsOrderPlacedEventToPaymentRequest() {
        OrderPlacedEvent event = new OrderPlacedEvent();
        event.setOrderId(42L);
        event.setTotalPrice(1250.0);
        event.setPaymentMethod("CARD");

        paymentConsumer.handleOrderPlaced(event);

        ArgumentCaptor<PaymentRequest> captor = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(paymentService).processPayment(captor.capture());
        assertEquals(42L, captor.getValue().getOrderId());
        assertEquals(1250.0, captor.getValue().getAmount());
        assertEquals("CARD", captor.getValue().getPaymentMethod());
    }

    @Test
    void defaultsPaymentMethodToUpi() {
        OrderPlacedEvent event = new OrderPlacedEvent();
        event.setOrderId(43L);
        event.setTotalPrice(300.0);

        paymentConsumer.handleOrderPlaced(event);

        ArgumentCaptor<PaymentRequest> captor = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(paymentService).processPayment(captor.capture());
        assertEquals("UPI", captor.getValue().getPaymentMethod());
    }
}
