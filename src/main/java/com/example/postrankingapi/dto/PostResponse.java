package com.example.postrankingapi.dto;

import com.example.postrankingapi.domain.Post;
import java.time.LocalDateTime;

public record PostResponse(
        Long postId,
        String title,
        String content,
        String author,
        long viewCount,
        long likeCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static PostResponse from(Post post) {
        return new PostResponse(
                post.getId(),
                post.getTitle(),
                post.getContent(),
                post.getAuthor(),
                post.getViewCount(),
                post.getLikeCount(),
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }
}
