package com.kovil.returns.internal;

import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff oversight of returns: filtered list (incl. help requests) and detail. Read-only. */
@Service
public class AdminReturnService {

  private static final int DEFAULT_LIMIT = 50;
  private static final int MAX_LIMIT = 100;

  private final ReturnRepository repo;

  AdminReturnService(ReturnRepository repo) {
    this.repo = repo;
  }

  @Transactional(readOnly = true)
  public List<ReturnView> list(
      ReturnStatus status, ReturnKind kind, Boolean helpRequested, Integer limit) {
    int size = limit == null ? DEFAULT_LIMIT : Math.clamp(limit, 1, MAX_LIMIT);
    boolean helpOnly = Boolean.TRUE.equals(helpRequested);
    return repo.listForAdmin(status, kind, helpOnly, size).stream().map(ReturnViews::of).toList();
  }

  @Transactional(readOnly = true)
  public ReturnView get(UUID id) {
    return repo.findById(id).map(ReturnViews::of).orElseThrow(ReturnErrors::notFound);
  }
}
