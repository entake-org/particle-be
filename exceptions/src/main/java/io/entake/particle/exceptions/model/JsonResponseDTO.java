package io.entake.particle.exceptions.model;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The dto that represents the json message sent back to clients in error situations.
 *
 * @author ndimola
 */
public class JsonResponseDTO {

	private Integer status;
	private String error;
	private String message;
	private LocalDateTime timestamp;

	public JsonResponseDTO() {
		this.timestamp = LocalDateTime.now(ZoneOffset.UTC);
	}

	public JsonResponseDTO(String message) {
		this.message = message;
		this.timestamp = LocalDateTime.now(ZoneOffset.UTC);
	}

	public Integer getStatus() {
		return status;
	}

	public void setStatus(Integer status) {
		this.status = status;
	}

	public String getError() {
		return error;
	}

	public void setError(String error) {
		this.error = error;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public LocalDateTime getTimestamp() {
		return timestamp;
	}

	public void setTimestamp(LocalDateTime timestamp) {
		this.timestamp = timestamp;
	}

	public String getFormattedTimestamp() {
		return timestamp == null ? null : timestamp.format(DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm:ss a", Locale.US));
	}

}
