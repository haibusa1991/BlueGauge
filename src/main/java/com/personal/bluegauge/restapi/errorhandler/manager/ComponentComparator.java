package com.personal.bluegauge.restapi.errorhandler.manager;

import com.personal.bluegauge.restapi.errorhandler.base.ErrorHandlerComponent;
import org.springframework.core.annotation.Order;

import java.util.Arrays;
import java.util.Comparator;

public class ComponentComparator implements Comparator<ErrorHandlerComponent> {
    @Override
    public int compare(ErrorHandlerComponent component1, ErrorHandlerComponent component2) {
        int component1order = Arrays.stream(component1.getClass().getAnnotations())
                .filter(annotation -> annotation.annotationType().equals(Order.class))
                .findFirst()
                .map(annotation -> (Order) annotation)
                .map(Order::value)
                .orElse(2);

        int component2order = Arrays.stream(component2.getClass().getAnnotations())
                .filter(annotation -> annotation.annotationType().equals(Order.class))
                .findFirst()
                .map(annotation -> (Order) annotation)
                .map(Order::value)
                .orElse(2);

        if (component1order == 2 && component2order == 2) {
            return 0;
        }

        return Integer.compare(component1order, component2order);
    }
}
