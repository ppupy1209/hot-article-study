package com.example.postrankingapi.dto;

import com.example.postrankingapi.domain.Post;
import java.time.LocalDateTime;

public record RankingPostResponse(
        Long postId,
        String title,
        String author,
        long viewCount,
        long likeCount,
        long score,
        LocalDateTime createdAt
) {

    public static RankingPostResponse from(Post post) {
        return new RankingPostResponse(
                post.getId(),
                post.getTitle(),
                post.getAuthor(),
                post.getViewCount(),
                post.getLikeCount(),
                post.calculateScore(),
                post.getCreatedAt()
        );
    }
}
