package com.kovil.system.dashboard;

import com.kovil.system.registry.SettingJson;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/** Saves each user's widget order. Rows are per user; nothing here is global. */
@Service
public class DashboardLayoutService {

  private final JdbcClient jdbc;

  public DashboardLayoutService(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Transactional(readOnly = true)
  public List<String> get(long userId) {
    return jdbc.sql("SELECT widget_ids::text FROM dashboard_layout WHERE user_id = :u")
        .param("u", userId)
        .query(String.class)
        .optional()
        .map(DashboardLayoutService::ids)
        .orElse(List.of());
  }

  @Transactional
  public List<String> save(long userId, List<String> requested) {
    List<String> order = DashboardWidget.validatedOrder(requested);
    jdbc.sql(
            """
            INSERT INTO dashboard_layout (user_id, widget_ids, updated_at)
            VALUES (:u, CAST(:w AS jsonb), now())
            ON CONFLICT (user_id) DO UPDATE
              SET widget_ids = EXCLUDED.widget_ids, updated_at = now()
            """)
        .param("u", userId)
        .param("w", SettingJson.of(order).toString())
        .update();
    return order;
  }

  private static List<String> ids(String json) {
    List<String> out = new ArrayList<>();
    for (JsonNode node : SettingJson.parse(json)) {
      out.add(node.asString());
    }
    return out;
  }
}
