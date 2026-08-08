package com.example.aistudyassistant.modules.studyclass.controller;

import com.example.aistudyassistant.common.ApiResponse;
import com.example.aistudyassistant.modules.studyclass.dto.ClassChallengeCreateRequest;
import com.example.aistudyassistant.modules.studyclass.dto.ClassChallengeRankingVO;
import com.example.aistudyassistant.modules.studyclass.dto.ClassChallengeSubmitRequest;
import com.example.aistudyassistant.modules.studyclass.dto.ClassChallengeVO;
import com.example.aistudyassistant.modules.studyclass.dto.ClassPostCreateRequest;
import com.example.aistudyassistant.modules.studyclass.dto.ClassPostVO;
import com.example.aistudyassistant.modules.studyclass.service.ClassCommunityService;
import com.example.aistudyassistant.modules.user.entity.LoginUser;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/classes")
public class ClassCommunityController {

    private final ClassCommunityService classCommunityService;

    public ClassCommunityController(ClassCommunityService classCommunityService) {
        this.classCommunityService = classCommunityService;
    }

    @GetMapping("/{id}/posts")
    public ApiResponse<List<ClassPostVO>> listPosts(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(classCommunityService.listPosts(loginUser.getUserId(), id));
    }

    @PostMapping("/{id}/posts")
    public ApiResponse<ClassPostVO> createPost(Authentication authentication,
                                               @PathVariable Long id,
                                               @Valid @RequestBody ClassPostCreateRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(classCommunityService.createPost(loginUser.getUserId(), id, request));
    }

    @GetMapping("/{id}/challenges")
    public ApiResponse<List<ClassChallengeVO>> listChallenges(Authentication authentication, @PathVariable Long id) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(classCommunityService.listChallenges(loginUser.getUserId(), id));
    }

    @PostMapping("/{id}/challenges")
    public ApiResponse<ClassChallengeVO> createChallenge(Authentication authentication,
                                                         @PathVariable Long id,
                                                         @Valid @RequestBody ClassChallengeCreateRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(classCommunityService.createChallenge(loginUser.getUserId(), id, request));
    }

    @PostMapping("/{id}/challenges/{challengeId}/submit")
    public ApiResponse<Void> submitChallenge(Authentication authentication,
                                             @PathVariable Long id,
                                             @PathVariable Long challengeId,
                                             @Valid @RequestBody ClassChallengeSubmitRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        classCommunityService.submitChallenge(loginUser.getUserId(), id, challengeId, request);
        return ApiResponse.success("提交成功", null);
    }

    @GetMapping("/{id}/challenges/rankings")
    public ApiResponse<List<ClassChallengeRankingVO>> rankings(Authentication authentication,
                                                               @PathVariable Long id,
                                                               @RequestParam Long challengeId) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return ApiResponse.success(classCommunityService.getChallengeRankings(loginUser.getUserId(), id, challengeId));
    }

    @DeleteMapping("/{id}/posts/{postId}")
    public ApiResponse<Void> deletePost(Authentication authentication,
                                        @PathVariable Long id,
                                        @PathVariable Long postId) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        classCommunityService.deletePost(loginUser.getUserId(), id, postId);
        return ApiResponse.success("删除成功", null);
    }

    @PutMapping("/{id}/posts/{postId}")
    public ApiResponse<Void> updatePost(Authentication authentication,
                                        @PathVariable Long id,
                                        @PathVariable Long postId,
                                        @Valid @RequestBody ClassPostCreateRequest request) {
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        classCommunityService.updatePost(loginUser.getUserId(), id, postId, request);
        return ApiResponse.success("更新成功", null);
    }
}
