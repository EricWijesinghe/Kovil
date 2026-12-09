package com.kovil.returns.internal;

import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff oversight of returns: filtered list and detail. Read-only. */
@Service
public class AdminReturnService {

  private static final int DEFAULT_LIMIT = 50;
  private static final int MAX_LIMIT = 100;

  private final ReturnRepository repo;

  AdminReturnService(ReturnRepository repo) {
    this.repo = repo;
  }

  @Transactional(readOnly = true)
  public List<ReturnView> list(ReturnStatus status, ReturnKind kind, Integer limit) {
    int size = limit == null ? DEFAULT_LIMIT : Math.clamp(limit, 1, MAX_LIMIT);
    return repo.listForAdmin(status, kind, size).stream().map(ReturnViews::of).toList();
  }

  /** Claims mediation queue: returns where the buyer asked Kovil for help. */
  @Transactional(readOnly = true)
  public List<ReturnView> helpRequests(Integer limit) {
    int size = limit == null ? DEFAULT_LIMIT : Math.clamp(limit, 1, MAX_LIMIT);
    return repo.listHelpRequests(size).stream().map(ReturnViews::of).toList();
  }

  @Transactional(readOnly = true)
  public ReturnView get(UUID id) {
    return repo.findById(id).map(ReturnViews::of).orElseThrow(ReturnErrors::notFound);
  }
}
