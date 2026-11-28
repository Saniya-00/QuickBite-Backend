package com.quickbite.orderservice.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.quickbite.orderservice.dto.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler(ForbiddenException.class)
	public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenException ex) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler(UnauthorizedException.class)
	public ResponseEntity<ErrorResponse> handleUnauthorized(UnauthorizedException ex) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler({ ObjectOptimisticLockingFailureException.class, IllegalStateException.class })
	public ResponseEntity<ErrorResponse> handleConflict(Exception ex) {
		String message = ex instanceof ObjectOptimisticLockingFailureException
				? "This order was just claimed by another delivery rider"
				: ex.getMessage();
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse(message));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
		String message = ex.getBindingResult().getFieldErrors().stream()
				.map(error -> error.getField() + " " + error.getDefaultMessage())
				.collect(Collectors.joining(", "));
		return ResponseEntity.badRequest().body(new ErrorResponse(message));
	}

	@ExceptionHandler(PaymentDeclinedException.class)
	public ResponseEntity<ErrorResponse> handlePaymentDeclined(PaymentDeclinedException ex) {
		return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler(PaymentPendingException.class)
	public ResponseEntity<Map<String, Object>> handlePaymentPending(PaymentPendingException ex) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("message", ex.getMessage());
		body.put("code", "PAYMENT_SERVICE_UNAVAILABLE");
		body.put("orderStatus", "PAYMENT_PENDING");
		body.put("retryAfterSeconds", ex.getRetryAfterSeconds());
		if (ex.getOrderId() != null) {
			body.put("orderId", ex.getOrderId());
		}
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
	}
}
