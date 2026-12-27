package com.andr3yqq.cosmeticsshop.order;

import com.andr3yqq.cosmeticsshop.exception.ConflictException;

public class InvalidOrderStatusTransitionException extends ConflictException {

    public InvalidOrderStatusTransitionException(OrderStatus from, OrderStatus to) {
        super("Cannot change order status from " + from + " to " + to);
    }
}
