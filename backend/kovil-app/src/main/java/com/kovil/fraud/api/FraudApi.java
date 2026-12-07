package com.kovil.fraud.api;

import com.kovil.fraud.api.FraudDtos.AssessRequest;
import com.kovil.fraud.api.FraudDtos.AssessmentView;
import com.kovil.fraud.internal.FraudService;
import org.springframework.stereotype.Service;

/** Facade for checkout: call once per paid order. Other modules must not reach internal types. */
@Service
public class FraudApi {

  private final FraudService service;

  public FraudApi(FraudService service) {
    this.service = service;
  }

  public AssessmentView assess(AssessRequest request) {
    return service.assess(request);
  }
}
