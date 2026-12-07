package com.kovil.ads.api;

import com.kovil.ads.CreativeFramePolicy;
import com.kovil.ads.ServingService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Creative HTML for the sandboxed iframe. Served only when the request arrives on the usercontent
 * host; every other host gets 404 (fail closed when the origin is not configured).
 */
@RestController
@RequestMapping("/v1/ads/frames")
class AdFrameController {

  private final ServingService serving;
  private final String usercontentOrigin;
  private final String webOrigin;
  private final String mediaOrigin;

  AdFrameController(
      ServingService serving,
      @Value("${kovil.ads.usercontent-origin:}") String usercontentOrigin,
      @Value("${kovil.ads.web-origin:}") String webOrigin,
      @Value("${kovil.ads.media-origin:}") String mediaOrigin) {
    this.serving = serving;
    this.usercontentOrigin = usercontentOrigin;
    this.webOrigin = webOrigin;
    this.mediaOrigin = mediaOrigin;
  }

  @PreAuthorize("permitAll()")
  @GetMapping("/{serveId}")
  ResponseEntity<String> frame(HttpServletRequest request, @PathVariable UUID serveId) {
    if (webOrigin.isBlank()
        || !CreativeFramePolicy.servedFrom(request.getServerName(), usercontentOrigin)) {
      return ResponseEntity.notFound().build();
    }
    return serving
        .servedHtml(serveId)
        .map(
            html ->
                ResponseEntity.ok()
                    .header(
                        "Content-Security-Policy", CreativeFramePolicy.csp(webOrigin, mediaOrigin))
                    .header("X-Content-Type-Options", "nosniff")
                    .header("Cache-Control", "private, max-age=300")
                    .contentType(MediaType.TEXT_HTML)
                    .body(html))
        .orElseGet(() -> ResponseEntity.notFound().<String>build());
  }
}
