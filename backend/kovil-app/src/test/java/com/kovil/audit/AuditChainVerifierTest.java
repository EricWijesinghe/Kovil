package com.kovil.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class AuditChainVerifierTest {

  private static final String H1 = "a".repeat(64);
  private static final String H2 = "b".repeat(64);
  private static final String H3 = "c".repeat(64);

  private static List<ChainLink> intact() {
    return List.of(
        new ChainLink(1, null, H1, H1), new ChainLink(2, H1, H2, H2), new ChainLink(3, H2, H3, H3));
  }

  @Test
  void intactChainHasNoBreak() {
    assertThat(AuditChainVerifier.firstBrokenSeq(intact())).isEmpty();
  }

  @Test
  void emptyChainHasNoBreak() {
    assertThat(AuditChainVerifier.firstBrokenSeq(List.of())).isEmpty();
  }

  @Test
  void editedRowIsDetected() {
    List<ChainLink> tampered =
        List.of(
            new ChainLink(1, null, H1, H1),
            new ChainLink(2, H1, H2, H3), // recomputed hash no longer matches stored
            new ChainLink(3, H2, H3, H3));
    assertThat(AuditChainVerifier.firstBrokenSeq(tampered)).contains(2L);
  }

  @Test
  void relinkedPrevHashIsDetected() {
    List<ChainLink> relinked =
        List.of(new ChainLink(1, null, H1, H1), new ChainLink(2, H3, H2, H2));
    assertThat(AuditChainVerifier.firstBrokenSeq(relinked)).contains(2L);
  }

  @Test
  void deletedRowLeavesSeqGap() {
    List<ChainLink> gap = List.of(new ChainLink(1, null, H1, H1), new ChainLink(3, H1, H3, H3));
    assertThat(AuditChainVerifier.firstBrokenSeq(gap)).contains(3L);
  }
}
