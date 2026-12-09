package com.kovil.chat.internal;

import com.kovil.shared.error.ProblemException;

final class ReplyDeadlineErrors {

  private ReplyDeadlineErrors() {}

  static ProblemException notEscalated() {
    return ProblemException.notFound("chat thread is not escalated");
  }
}
