package ca.gbc.comp3095.orderservice.exception;


import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(OutOfStockException.class)
    public ProblemDetail handleOutStockException(OutOfStockException exception) {
        // RFC 9457: "detail" carries the occurrence-specific explanation (which SKUs failed),
        // while "title" is the short, generic summary of the problem type.
        ProblemDetail problem
                = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setTitle("Items out of stock");
        return problem;
    }



}
