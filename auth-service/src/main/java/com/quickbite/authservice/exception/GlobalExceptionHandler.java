package com.quickbite.authservice.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.quickbite.authservice.dto.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(DuplicateEmailException.class)
	public ResponseEntity<ErrorResponse> handleDuplicateEmail(DuplicateEmailException ex) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<Map<String, Object>> handleConflict(ConflictException ex) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("error", ex.getMessage());
		body.put("message", ex.getMessage());
		if (ex.getCode() != null) {
			body.put("code", ex.getCode());
		}
		if (ex.getApplicationCode() != null) {
			body.put("applicationCode", ex.getApplicationCode());
		}
		if (ex.getApplicationStatus() != null) {
			body.put("applicationStatus", ex.getApplicationStatus());
		}
		return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
	}

	@ExceptionHandler(TooManyRequestsException.class)
	public ResponseEntity<ErrorResponse> handleTooManyRequests(TooManyRequestsException ex) {
		return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler(BadRequestException.class)
	public ResponseEntity<ErrorResponse> handleBadRequest(BadRequestException ex) {
		return ResponseEntity.badRequest().body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler({ ObjectOptimisticLockingFailureException.class, IllegalStateException.class })
	public ResponseEntity<ErrorResponse> handleConcurrentState(Exception ex) {
		String msg = ex instanceof ObjectOptimisticLockingFailureException
				? "This application was already updated concurrently by another administrator"
				: ex.getMessage();
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse(msg));
	}

	@ExceptionHandler(InvalidCredentialsException.class)
	public ResponseEntity<ErrorResponse> handleInvalidCredentials(InvalidCredentialsException ex) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler(ForbiddenOperationException.class)
	public ResponseEntity<ErrorResponse> handleForbidden(ForbiddenOperationException ex) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler(InvalidCaptchaException.class)
	public ResponseEntity<ErrorResponse> handleInvalidCaptcha(InvalidCaptchaException ex) {
		return ResponseEntity.badRequest().body(new ErrorResponse(ex.getMessage()));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
		return ResponseEntity.badRequest().body(new ErrorResponse("Invalid request payload or role value"));
	}

	@ExceptionHandler(InvalidRegistrationRoleException.class)
	public ResponseEntity<ErrorResponse> handleInvalidRegistrationRole(InvalidRegistrationRoleException ex) {
		return ResponseEntity.badRequest().body(new ErrorResponse(ex.getMessage()));
	}
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
		String message = ex.getBindingResult().getFieldErrors().stream()
				.map(error -> error.getField() + " " + error.getDefaultMessage())
				.collect(Collectors.joining(", "));
		return ResponseEntity.badRequest().body(new ErrorResponse(message));
	}
}
