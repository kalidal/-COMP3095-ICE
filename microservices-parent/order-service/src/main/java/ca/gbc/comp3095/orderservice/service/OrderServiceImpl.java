package ca.gbc.comp3095.orderservice.service;


import ca.gbc.comp3095.orderservice.client.InventoryClient;
import ca.gbc.comp3095.orderservice.dto.OrderLineItemDto;
import ca.gbc.comp3095.orderservice.dto.OrderRequest;
import ca.gbc.comp3095.orderservice.exception.OutOfStockException;
import ca.gbc.comp3095.orderservice.model.Order;
import ca.gbc.comp3095.orderservice.model.OrderLineItem;
import ca.gbc.comp3095.orderservice.repository.OrderRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;

    private final InventoryClient inventoryClient;

    @Override
    public void placeOrder(OrderRequest orderRequest) {

        List<String> unavailable = orderRequest.items().stream()
                .filter(item -> !inventoryClient.isInStock(item.skuCode(), item.quantity()))
                .map(OrderLineItemDto::skuCode)
                .toList();

        if (!unavailable.isEmpty()) {
            log.info("Order refused, not in stock: {}", unavailable);
            throw new OutOfStockException(unavailable);
        }

        Order order = Order.builder()
                .orderNumber(UUID.randomUUID().toString())
                .build();

        // Map each DTO to an OrderLineItem entity, setting the back-reference
        // so Hibernate can write the order_id FK on the child table
        List<OrderLineItem> lineItems = orderRequest.items().stream()
                .map( dto -> OrderLineItem.builder()
                        .skuCode(dto.skuCode())
                        .price(dto.price())
                        .quantity(dto.quantity())
                        .order(order)
                        .build())
                .toList();

        order.setOrderLineItems(lineItems);
        Order savedOrder = orderRepository.save(order);

        log.info("Order {} placed with {} line items",
                savedOrder.getOrderNumber(), lineItems.size());

    }


}
