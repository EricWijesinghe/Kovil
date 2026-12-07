package com.kovil.settlement.internal;

import com.kovil.settlement.api.ReconBreakView;
import java.util.List;
import org.springframework.stereotype.Service;

/** Console read side of recon_break. */
@Service
public class ReconBreakService {

  static final int MAX_LIMIT = 200;
  static final int DEFAULT_LIMIT = 50;

  private final ReconBreakRepository repository;

  ReconBreakService(ReconBreakRepository repository) {
    this.repository = repository;
  }

  public List<ReconBreakView> list(String status, Integer limit) {
    String st = "RESOLVED".equals(status) ? "RESOLVED" : "OPEN";
    int lim = limit == null ? DEFAULT_LIMIT : Math.clamp(limit, 1, MAX_LIMIT);
    return repository.list(st, lim);
  }
}
