package cl.panalbit.panalsuite.tickets_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest(String author, @NotBlank @Size(max = 500) String text) {
}
