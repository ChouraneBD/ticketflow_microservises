package com.ticketflow.booking_service.exception;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import java.util.concurrent.TimeoutException;
@RestControllerAdvice
public class ApiExceptionHandler {
 @ExceptionHandler(BookingException.class) public ProblemDetail booking(BookingException ex,HttpServletRequest req){return detail(ex.getStatus(),ex.getMessage(),req);}
 @ExceptionHandler(MethodArgumentNotValidException.class) public ProblemDetail validation(MethodArgumentNotValidException ex,HttpServletRequest req){return detail(HttpStatus.BAD_REQUEST,"Request validation failed",req);}
 @ExceptionHandler({feign.RetryableException.class,io.github.resilience4j.circuitbreaker.CallNotPermittedException.class,TimeoutException.class,AsyncRequestTimeoutException.class}) public ProblemDetail unavailable(Exception ex,HttpServletRequest req){return detail(HttpStatus.SERVICE_UNAVAILABLE,"A required dependency is unavailable",req);}
 @ExceptionHandler(Exception.class) public ProblemDetail unexpected(Exception ex,HttpServletRequest req){return detail(HttpStatus.INTERNAL_SERVER_ERROR,"Unexpected booking service error",req);}
 private ProblemDetail detail(HttpStatus status,String message,HttpServletRequest req){ProblemDetail p=ProblemDetail.forStatusAndDetail(status,message);p.setInstance(java.net.URI.create(req.getRequestURI()));return p;}
}
