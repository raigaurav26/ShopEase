package com.shopease.payment.service;

import com.shopease.payment.dto.PaymentRequest;
import com.shopease.payment.dto.PaymentResponse;
import com.shopease.payment.model.Payment;
import com.shopease.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(paymentRepository);
    }

    @Test
    void processPaymentChargesNewOrder() {
        when(paymentRepository.findByOrderId(7L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        PaymentResponse response = paymentService.processPayment(new PaymentRequest(7L, 499.0, "CARD"));

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(saved.capture());
        assertEquals(7L, saved.getValue().getOrderId());
        assertEquals("SUCCESS", response.getStatus());
        assertEquals(499.0, response.getAmount());
        assertNotNull(response.getTransactionId());
        assertNotNull(response.getPaidAt());
    }

    @Test
    void processPaymentReturnsExistingPaymentForAlreadyPaidOrder() {
        Payment existing = new Payment(7L, 499.0, "CARD");
        existing.setId(1L);
        existing.setStatus("SUCCESS");
        existing.setTransactionId("txn-original");
        existing.setPaidAt(LocalDateTime.now());
        when(paymentRepository.findByOrderId(7L)).thenReturn(Optional.of(existing));

        PaymentResponse response = paymentService.processPayment(new PaymentRequest(7L, 499.0, "CARD"));

        verify(paymentRepository, never()).save(any());
        assertEquals(1L, response.getId());
        assertEquals("txn-original", response.getTransactionId());
    }

    @Test
    void processPaymentRejectsMissingOrderId() {
        assertThrows(IllegalArgumentException.class,
                () -> paymentService.processPayment(new PaymentRequest(null, 100.0, "UPI")));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void processPaymentRejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> paymentService.processPayment(new PaymentRequest(7L, 0.0, "UPI")));
        assertThrows(IllegalArgumentException.class,
                () -> paymentService.processPayment(new PaymentRequest(7L, -50.0, "UPI")));
        assertThrows(IllegalArgumentException.class,
                () -> paymentService.processPayment(new PaymentRequest(7L, Double.NaN, "UPI")));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void getPaymentByOrderIdThrowsWhenMissing() {
        when(paymentRepository.findByOrderId(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> paymentService.getPaymentByOrderId(99L));
        assertEquals("Payment not found for order: 99", ex.getMessage());
    }
}
