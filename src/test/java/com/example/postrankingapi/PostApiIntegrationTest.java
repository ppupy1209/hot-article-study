package com.example.postrankingapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.postrankingapi.domain.Post;
import com.example.postrankingapi.repository.PostRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class PostApiIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    PostRepository postRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        postRepository.deleteAll();
    }

    @Test
    void createsPost() throws Exception {
        mockMvc.perform(post("/api/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "첫 번째 게시글",
                                  "content": "게시글 내용입니다.",
                                  "author": "kim"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.postId").isNumber());

        assertThat(postRepository.count()).isEqualTo(1);
    }

    @Test
    void getsPostById() throws Exception {
        Long postId = createPost("제목", "내용", "kim");

        mockMvc.perform(get("/api/posts/{postId}", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postId").value(postId))
                .andExpect(jsonPath("$.title").value("제목"))
                .andExpect(jsonPath("$.content").value("내용"))
                .andExpect(jsonPath("$.author").value("kim"));
    }

    @Test
    void increasesViewCountWhenGettingPost() throws Exception {
        Long postId = createPost("제목", "내용", "kim");

        mockMvc.perform(get("/api/posts/{postId}", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewCount").value(1));

        mockMvc.perform(get("/api/posts/{postId}", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewCount").value(2));
    }

    @Test
    void increasesLikeCount() throws Exception {
        Long postId = createPost("제목", "내용", "kim");

        mockMvc.perform(post("/api/posts/{postId}/like", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(1));

        mockMvc.perform(post("/api/posts/{postId}/like", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(2));
    }

    @Test
    void getsPostsByLatestOrderWithPaging() throws Exception {
        Long firstPostId = createPost("첫 번째", "내용", "kim");
        Long secondPostId = createPost("두 번째", "내용", "lee");

        mockMvc.perform(get("/api/posts")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].postId").value(secondPostId))
                .andExpect(jsonPath("$.content[1].postId").value(firstPostId));
    }

    @Test
    void getsRankingByScoreAndLatestOrder() throws Exception {
        Long firstPostId = createPost("첫 번째", "내용", "kim");
        Long secondPostId = createPost("두 번째", "내용", "lee");
        Long thirdPostId = createPost("세 번째", "내용", "park");

        like(firstPostId, 2);
        like(secondPostId, 1);
        view(secondPostId, 3);
        view(thirdPostId, 1);

        mockMvc.perform(get("/api/posts/ranking")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].postId").value(secondPostId))
                .andExpect(jsonPath("$[0].score").value(6))
                .andExpect(jsonPath("$[1].postId").value(firstPostId))
                .andExpect(jsonPath("$[1].score").value(6))
                .andExpect(jsonPath("$[2].postId").value(thirdPostId))
                .andExpect(jsonPath("$[2].score").value(1));
    }

    @Test
    void getsRankingByPeriod() throws Exception {
        Long oldPostId = createPost("오래된 인기글", "내용", "kim");
        Long recentPostId = createPost("최근 인기글", "내용", "lee");
        like(oldPostId, 10);
        like(recentPostId, 1);
        jdbcTemplate.update(
                "update posts set created_at = dateadd('day', -10, current_timestamp) where id = ?",
                oldPostId
        );

        mockMvc.perform(get("/api/posts/ranking")
                        .param("period", "WEEKLY")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].postId").value(recentPostId))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void returnsValidationErrorWhenRankingPeriodIsInvalid() throws Exception {
        mockMvc.perform(get("/api/posts/ranking")
                        .param("period", "MONTHLY"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("period"));
    }

    @Test
    void returnsNotFoundWhenPostDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/posts/{postId}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("게시글을 찾을 수 없습니다."));
    }

    @Test
    void returnsValidationErrorWhenRequestIsInvalid() throws Exception {
        mockMvc.perform(post("/api/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "content": "게시글 내용입니다.",
                                  "author": "kim"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("요청 값이 올바르지 않습니다."))
                .andExpect(jsonPath("$.errors[0].field").value("title"));
    }

    @Test
    void increasesLikeCountExactlyWhenConcurrentLikeRequestsComeIn() throws Exception {
        Long postId = createPost("동시성 테스트", "내용", "kim");
        int requestCount = 50;
        int threadCount = 10;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(requestCount);
        AtomicInteger failureCount = new AtomicInteger();

        for (int i = 0; i < requestCount; i++) {
            executorService.submit(() -> {
                try {
                    readyLatch.countDown();
                    startLatch.await();
                    mockMvc.perform(post("/api/posts/{postId}/like", postId))
                            .andExpect(status().isOk());
                } catch (Exception exception) {
                    failureCount.incrementAndGet();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        assertThat(readyLatch.await(5, TimeUnit.SECONDS)).isTrue();
        startLatch.countDown();
        assertThat(doneLatch.await(10, TimeUnit.SECONDS)).isTrue();
        executorService.shutdown();

        Post post = postRepository.findById(postId).orElseThrow();
        assertThat(failureCount.get()).isZero();
        assertThat(post.getLikeCount()).isEqualTo(requestCount);
    }

    @Test
    void limitsRankingSizeToMaximumFifty() throws Exception {
        List<Long> postIds = new ArrayList<>();
        for (int i = 0; i < 55; i++) {
            postIds.add(createPost("제목 " + i, "내용", "kim"));
        }

        MvcResult result = mockMvc.perform(get("/api/posts/ranking")
                        .param("limit", "100"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(response).hasSize(50);
        assertThat(postIds).hasSize(55);
    }

    private Long createPost(String title, String content, String author) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "%s",
                                  "content": "%s",
                                  "author": "%s"
                                }
                                """.formatted(title, content, author)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.get("postId").asLong();
    }

    private void like(Long postId, int count) throws Exception {
        for (int i = 0; i < count; i++) {
            mockMvc.perform(post("/api/posts/{postId}/like", postId))
                    .andExpect(status().isOk());
        }
    }

    private void view(Long postId, int count) throws Exception {
        for (int i = 0; i < count; i++) {
            mockMvc.perform(get("/api/posts/{postId}", postId))
                    .andExpect(status().isOk());
        }
    }
}
