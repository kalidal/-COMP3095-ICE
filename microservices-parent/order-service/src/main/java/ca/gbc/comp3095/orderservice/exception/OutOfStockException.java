package ca.gbc.comp3095.orderservice.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.List;

@ResponseStatus(HttpStatus.CONFLICT)
public class OutOfStockException extends RuntimeException {

    public OutOfStockException(List<String> skuCodes) {
        super( "Not in stock: " + String.join(", ", skuCodes));
    }
}
