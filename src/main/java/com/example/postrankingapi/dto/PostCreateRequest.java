package com.example.postrankingapi.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PostCreateRequest(
        @NotBlank(message = "제목은 필수입니다.")
        @Size(max = 100, message = "제목은 최대 100자까지 입력할 수 있습니다.")
        String title,

        @NotBlank(message = "내용은 필수입니다.")
        @Size(max = 3000, message = "내용은 최대 3000자까지 입력할 수 있습니다.")
        String content,

        @NotBlank(message = "작성자는 필수입니다.")
        @Size(max = 50, message = "작성자는 최대 50자까지 입력할 수 있습니다.")
        String author
) {
}
