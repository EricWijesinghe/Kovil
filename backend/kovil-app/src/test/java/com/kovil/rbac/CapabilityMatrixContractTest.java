package com.kovil.rbac;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.shared.security.Role;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Checks every matrix cell, per role, against the markdown fixture. */
class CapabilityMatrixContractTest {

  private static final String FIXTURE = "/capability-matrix.md";
  private static final int COLUMNS = 6;

  @Test
  void everyCellMatchesFixture() throws IOException {
    List<String[]> rows = fixtureRows();
    assertThat(rows).hasSize(CapabilityMatrix.ROWS.size() * Role.values().length);
    for (String[] cells : rows) {
      Role role = Role.valueOf(cells[1]);
      Capability actual = CapabilityMatrix.forRoles(Set.of(role)).get(cells[0]);
      assertThat(actual).as(cells[0] + " / " + role).isNotNull();
      assertThat(actual.read()).as(cells[0] + " read " + role).isEqualTo(yes(cells[2]));
      assertThat(actual.write()).as(cells[0] + " write " + role).isEqualTo(yes(cells[3]));
      assertThat(actual.stepUp()).as(cells[0] + " step_up " + role).isEqualTo(yes(cells[4]));
      assertThat(actual.changeRequest())
          .as(cells[0] + " change_request " + role)
          .isEqualTo(yes(cells[5]));
    }
  }

  @Test
  void criticalKeysAreDeveloperWriteOnly() {
    for (CapabilityRow row : CapabilityMatrix.ROWS) {
      if (row.critical()) {
        assertThat(row.editMin()).as(row.key()).isEqualTo(Role.DEVELOPER);
      }
    }
  }

  private static boolean yes(String cell) {
    return switch (cell) {
      case "yes" -> true;
      case "no" -> false;
      default -> throw new IllegalArgumentException("bad cell: " + cell);
    };
  }

  private static List<String[]> fixtureRows() throws IOException {
    List<String[]> out = new ArrayList<>();
    try (InputStream in = CapabilityMatrixContractTest.class.getResourceAsStream(FIXTURE)) {
      assertThat(in).as("fixture on classpath").isNotNull();
      String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      for (String line : text.split("\n")) {
        if (!line.startsWith("| ") || line.startsWith("| key ")) {
          continue;
        }
        String[] cells = line.replaceAll("^\\||\\|$", "").split("\\|");
        for (int i = 0; i < cells.length; i++) {
          cells[i] = cells[i].trim();
        }
        assertThat(cells).hasSize(COLUMNS);
        out.add(cells);
      }
    }
    return out;
  }
}
