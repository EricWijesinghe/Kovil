package com.kovil.recs.api;

import static com.kovil.recs.api.RecoPermissions.RECO_MANAGE;

import com.kovil.recs.api.RecsDtos.RecoWeightsDto;
import com.kovil.recs.internal.RecoWeightsService;
import com.kovil.shared.security.Actor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin recommendation settings: weights, exploration tile ratio, new-product exposure (A-24). */
@RestController
@RequestMapping("/v1/admin/reco")
class AdminRecoController {

  private static final String MANAGE = "hasAuthority('" + RECO_MANAGE + "')";

  private final RecoWeightsService service;

  AdminRecoController(RecoWeightsService service) {
    this.service = service;
  }

  @GetMapping("/weights")
  @PreAuthorize(MANAGE)
  RecoWeightsDto weights() {
    return service.current();
  }

  @PutMapping("/weights")
  @PreAuthorize(MANAGE)
  RecoWeightsDto update(Authentication authentication, @RequestBody RecoWeightsDto body) {
    return service.update(Actor.from(authentication), body);
  }
}
