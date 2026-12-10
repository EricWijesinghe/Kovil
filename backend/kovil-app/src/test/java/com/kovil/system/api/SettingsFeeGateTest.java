package com.kovil.system.api;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.shared.error.ProblemException;
import com.kovil.system.FeeRefusalAudit;
import com.kovil.system.Setting;
import com.kovil.system.SettingSave;
import com.kovil.system.SettingScheduleService;
import com.kovil.system.SettingsService;
import com.kovil.system.UpdateOutcome;
import com.kovil.system.api.AdminSystemDtos.SettingUpdate;
import com.kovil.system.registry.SettingJson;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * Generic settings writes to a fee-managed key need settlement:fee:manage, not only setting:write.
 */
class SettingsFeeGateTest {

  private static final String KEY = "fees.pg.tossContractRateBp";
  private static final String FEE = "settlement:fee:manage";

  private final SettingsService service = mock(SettingsService.class);
  private final SettingsController controller =
      new SettingsController(
          service, mock(SettingScheduleService.class), mock(FeeRefusalAudit.class));

  private static Authentication auth(String... authorities) {
    return new UsernamePasswordAuthenticationToken(
        "1", null, List.of(authorities).stream().map(SimpleGrantedAuthority::new).toList());
  }

  @Test
  void settingWriteOnlyAdminIsRefusedOnGenericPutWithNoWrite() {
    Authentication admin = auth("setting:write");

    assertThatThrownBy(
            () -> controller.update(admin, KEY, null, new SettingUpdate(SettingJson.of("30"))))
        .isInstanceOf(ProblemException.class);
    verifyNoInteractions(service);
  }

  @Test
  void settingWriteOnlyAdminIsRefusedOnGroupSaveWithNoWrite() {
    Authentication admin = auth("setting:write");
    SettingSave save = new SettingSave(Map.of(KEY, SettingJson.of("30")), "x", false);

    assertThatThrownBy(() -> controller.saveGroup(admin, "integrations", null, save))
        .isInstanceOf(ProblemException.class);
    verifyNoInteractions(service);
  }

  @Test
  void feeAuthorityAllowsGenericPut() {
    Authentication fee = auth("setting:write", FEE);
    Setting row = new Setting(KEY, SettingJson.of("30"), false, Instant.EPOCH, null);
    when(service.update(any(), anyString(), any(), any()))
        .thenReturn(new UpdateOutcome.Applied(row));

    controller.update(fee, KEY, null, new SettingUpdate(SettingJson.of("30")));

    verify(service).requireFeeStepUp(any(), eq(KEY), isNull());
    verify(service).update(any(), anyString(), any(), any());
    verify(service, never()).save(any(), any(), any(), any());
  }
}
