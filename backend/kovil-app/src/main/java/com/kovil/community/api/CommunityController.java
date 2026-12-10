package com.kovil.community.api;

import static com.kovil.community.api.CommunityPermissions.viewerOf;

import com.kovil.community.api.CommunityDtos.CommentView;
import com.kovil.community.api.CommunityDtos.CreatedComment;
import com.kovil.community.api.CommunityDtos.CreatedPost;
import com.kovil.community.api.CommunityDtos.EditPost;
import com.kovil.community.api.CommunityDtos.NewComment;
import com.kovil.community.api.CommunityDtos.NewPost;
import com.kovil.community.api.CommunityDtos.PostView;
import com.kovil.community.api.CommunityDtos.PurchasedProduct;
import com.kovil.community.api.CommunityDtos.ReportRequest;
import com.kovil.community.internal.CommunityService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Community reads are open to guests; every write needs community:write. */
@RestController
@RequestMapping("/v1/community")
public class CommunityController {

  private final CommunityService service;

  public CommunityController(CommunityService service) {
    this.service = service;
  }

  @GetMapping("/posts")
  @PreAuthorize("permitAll()")
  public CursorPage<PostView> list(
      Authentication authentication,
      @RequestParam(required = false) String kind,
      @RequestParam(required = false) String topic,
      @RequestParam(required = false) String lang,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.listPosts(viewerOf(authentication), kind, topic, lang, cursor, limit);
  }

  @GetMapping("/products/{productId}/ootd")
  @PreAuthorize("permitAll()")
  public CursorPage<PostView> ootdForProduct(
      Authentication authentication,
      @PathVariable UUID productId,
      @RequestParam(required = false) String lang,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.listOotdForProduct(viewerOf(authentication), productId, lang, cursor, limit);
  }

  @GetMapping("/posts/mine")
  @PreAuthorize("isAuthenticated()")
  public CursorPage<PostView> mine(
      Authentication authentication,
      @RequestParam(required = false) String kind,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.listMine(viewerOf(authentication), kind, cursor, limit);
  }

  @GetMapping("/tag-candidates")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public List<PurchasedProduct> tagCandidates(Authentication authentication) {
    return service.tagCandidates(Actor.from(authentication).userId());
  }

  @PostMapping("/posts")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<CreatedPost> create(
      Authentication authentication, @RequestBody NewPost request) {
    CreatedPost created = service.createPost(Actor.from(authentication).userId(), request);
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  @GetMapping("/posts/{postId}")
  @PreAuthorize("permitAll()")
  public PostView get(
      Authentication authentication,
      @PathVariable UUID postId,
      @RequestParam(required = false) String lang) {
    return service.findPost(viewerOf(authentication), postId, lang);
  }

  @PatchMapping("/posts/{postId}")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<Void> edit(
      Authentication authentication, @PathVariable UUID postId, @RequestBody EditPost request) {
    service.editPost(Actor.from(authentication).userId(), postId, request.body());
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/posts/{postId}")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<Void> delete(Authentication authentication, @PathVariable UUID postId) {
    service.deletePost(Actor.from(authentication).userId(), postId);
    return ResponseEntity.noContent().build();
  }

  @PutMapping("/posts/{postId}/like")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<Void> like(Authentication authentication, @PathVariable UUID postId) {
    service.like(Actor.from(authentication).userId(), postId);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/posts/{postId}/like")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<Void> unlike(Authentication authentication, @PathVariable UUID postId) {
    service.unlike(Actor.from(authentication).userId(), postId);
    return ResponseEntity.noContent().build();
  }

  @PutMapping("/posts/{postId}/save")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<Void> save(Authentication authentication, @PathVariable UUID postId) {
    service.save(Actor.from(authentication).userId(), postId);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/posts/{postId}/save")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<Void> unsave(Authentication authentication, @PathVariable UUID postId) {
    service.unsave(Actor.from(authentication).userId(), postId);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/posts/{postId}/reports")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<Void> report(
      Authentication authentication,
      @PathVariable UUID postId,
      @RequestBody ReportRequest request) {
    service.report(Actor.from(authentication).userId(), postId, request.reason());
    return ResponseEntity.noContent().build();
  }

  @PutMapping("/posts/{postId}/author-block")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<Void> block(Authentication authentication, @PathVariable UUID postId) {
    service.block(Actor.from(authentication).userId(), postId);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/posts/{postId}/author-block")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<Void> unblock(Authentication authentication, @PathVariable UUID postId) {
    service.unblock(Actor.from(authentication).userId(), postId);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/posts/{postId}/comments")
  @PreAuthorize("permitAll()")
  public CursorPage<CommentView> comments(
      Authentication authentication,
      @PathVariable UUID postId,
      @RequestParam(required = false) String lang,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.listComments(viewerOf(authentication), postId, lang, cursor, limit);
  }

  @PostMapping("/posts/{postId}/comments")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<CreatedComment> comment(
      Authentication authentication, @PathVariable UUID postId, @RequestBody NewComment request) {
    CreatedComment created =
        service.addComment(Actor.from(authentication).userId(), postId, request);
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  @DeleteMapping("/comments/{commentId}")
  @PreAuthorize("hasAuthority('" + CommunityPermissions.WRITE + "')")
  public ResponseEntity<Void> deleteComment(
      Authentication authentication, @PathVariable UUID commentId) {
    service.deleteComment(Actor.from(authentication).userId(), commentId);
    return ResponseEntity.noContent().build();
  }
}
