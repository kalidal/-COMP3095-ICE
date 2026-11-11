package ca.gbc.comp3095.orderservice.exception;


import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(OutOfStockException.class)
    public ProblemDetail handleOutStockException(OutOfStockException exception) {
        ProblemDetail problem
                = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());;
        problem.setDetail("Items out of Stock");
        return problem;
    }



}
