package com.example.postrankingapi.controller;

import com.example.postrankingapi.dto.PostCreateRequest;
import com.example.postrankingapi.dto.PostCreateResponse;
import com.example.postrankingapi.dto.PostResponse;
import com.example.postrankingapi.dto.RankingPeriod;
import com.example.postrankingapi.dto.RankingPostResponse;
import com.example.postrankingapi.service.PostService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostCreateResponse create(@Valid @RequestBody PostCreateRequest request) {
        return postService.create(request);
    }

    @GetMapping("/{postId}")
    public PostResponse getById(@PathVariable Long postId) {
        return postService.getById(postId);
    }

    @PostMapping("/{postId}/like")
    public PostResponse like(@PathVariable Long postId) {
        return postService.like(postId);
    }

    @GetMapping
    public Page<PostResponse> getPosts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return postService.getPosts(page, size);
    }

    @GetMapping("/ranking")
    public List<RankingPostResponse> getRanking(
            @RequestParam(required = false) Integer limit,
            @RequestParam(defaultValue = "ALL") RankingPeriod period
    ) {
        return postService.getRanking(limit, period);
    }
}
