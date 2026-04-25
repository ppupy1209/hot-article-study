package com.example.postrankingapi.service;

import com.example.postrankingapi.domain.Post;
import com.example.postrankingapi.dto.PostCreateRequest;
import com.example.postrankingapi.dto.PostCreateResponse;
import com.example.postrankingapi.dto.PostResponse;
import com.example.postrankingapi.dto.RankingPeriod;
import com.example.postrankingapi.dto.RankingPostResponse;
import com.example.postrankingapi.exception.PostNotFoundException;
import com.example.postrankingapi.repository.PostRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostService {

    private static final int DEFAULT_RANKING_LIMIT = 10;
    private static final int MAX_RANKING_LIMIT = 50;

    private final PostRepository postRepository;

    public PostService(PostRepository postRepository) {
        this.postRepository = postRepository;
    }

    @Transactional
    public PostCreateResponse create(PostCreateRequest request) {
        Post post = postRepository.save(new Post(request.title(), request.content(), request.author()));
        return new PostCreateResponse(post.getId());
    }

    @Transactional
    public PostResponse getById(Long postId) {
        int updatedRows = postRepository.increaseViewCount(postId);
        if (updatedRows == 0) {
            throw new PostNotFoundException();
        }

        return PostResponse.from(findPost(postId));
    }

    @Transactional
    public PostResponse like(Long postId) {
        int updatedRows = postRepository.increaseLikeCount(postId);
        if (updatedRows == 0) {
            throw new PostNotFoundException();
        }

        return PostResponse.from(findPost(postId));
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> getPosts(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return postRepository.findAll(pageRequest).map(PostResponse::from);
    }

    @Transactional(readOnly = true)
    public List<RankingPostResponse> getRanking(Integer limit, RankingPeriod period) {
        int safeLimit = normalizeLimit(limit);
        RankingPeriod safePeriod = period == null ? RankingPeriod.ALL : period;
        PageRequest pageRequest = PageRequest.of(0, safeLimit);

        if (safePeriod == RankingPeriod.ALL) {
            return postRepository.findRanking(pageRequest)
                    .stream()
                    .map(RankingPostResponse::from)
                    .toList();
        }

        LocalDateTime startAt = safePeriod.getStartAt(LocalDateTime.now());
        return postRepository.findRankingByCreatedAtAfter(startAt, pageRequest)
                .stream()
                .map(RankingPostResponse::from)
                .toList();
    }

    private Post findPost(Long postId) {
        return postRepository.findById(postId)
                .orElseThrow(PostNotFoundException::new);
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_RANKING_LIMIT;
        }
        if (limit < 1) {
            return DEFAULT_RANKING_LIMIT;
        }
        return Math.min(limit, MAX_RANKING_LIMIT);
    }
}
