package com.kovil.system.ops;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.system.ops.VersionGate.Verdict;
import org.junit.jupiter.api.Test;

class VersionGateTest {

  @Test
  void atOrAboveFloorPasses() {
    assertThat(VersionGate.verdict("2.0.0", "2.0.0", true)).isEqualTo(Verdict.OK);
    assertThat(VersionGate.verdict("2.0.1", "2.0.0", true)).isEqualTo(Verdict.OK);
  }

  @Test
  void belowFloorIsHardOrSoftByMode() {
    assertThat(VersionGate.verdict("1.9.9", "2.0.0", true)).isEqualTo(Verdict.HARD_UPDATE);
    assertThat(VersionGate.verdict("1.9.9", "2.0.0", false)).isEqualTo(Verdict.SOFT_UPDATE);
  }

  @Test
  void comparesNumericallyNotLexically() {
    assertThat(VersionGate.verdict("1.9.0", "1.10.0", true)).isEqualTo(Verdict.HARD_UPDATE);
    assertThat(VersionGate.verdict("1.10.0", "1.9.0", true)).isEqualTo(Verdict.OK);
  }

  @Test
  void unparseableOrMissingClientVersionFailsClosedOnlyWhenPresent() {
    assertThat(VersionGate.verdict("", "1.0.0", true)).isEqualTo(Verdict.HARD_UPDATE);
    assertThat(VersionGate.verdict("latest", "1.0.0", true)).isEqualTo(Verdict.HARD_UPDATE);
    assertThat(VersionGate.verdict(null, "9.9.9", true)).isEqualTo(Verdict.OK);
  }
}
