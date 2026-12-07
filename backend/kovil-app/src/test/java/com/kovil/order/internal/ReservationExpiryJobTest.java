package com.kovil.order.internal;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReservationExpiryJobTest {

  @Test
  void failingOrderDoesNotBlockOrdersBehindIt() {
    OrderRepository repo = mock(OrderRepository.class);
    OrderService orders = mock(OrderService.class);
    UUID poison = UUID.randomUUID();
    UUID healthy = UUID.randomUUID();
    when(repo.expiredPending(anyInt())).thenReturn(List.of(poison, healthy));
    doThrow(new IllegalStateException("db")).when(orders).expireIfPending(poison);

    new ReservationExpiryJob(repo, orders).expireHolds();

    verify(orders).expireIfPending(healthy);
  }
}
