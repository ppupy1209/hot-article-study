package com.example.postrankingapi.repository;

import com.example.postrankingapi.domain.Post;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, Long> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Post p set p.viewCount = p.viewCount + 1 where p.id = :postId")
    int increaseViewCount(@Param("postId") Long postId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Post p set p.likeCount = p.likeCount + 1 where p.id = :postId")
    int increaseLikeCount(@Param("postId") Long postId);

    @Query("select p from Post p order by (p.likeCount * 3 + p.viewCount) desc, p.createdAt desc")
    List<Post> findRanking(Pageable pageable);

    @Query("""
            select p
            from Post p
            where p.createdAt >= :startAt
            order by (p.likeCount * 3 + p.viewCount) desc, p.createdAt desc
            """)
    List<Post> findRankingByCreatedAtAfter(@Param("startAt") LocalDateTime startAt, Pageable pageable);
}
