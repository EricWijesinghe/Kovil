package com.kovil.analytics.internal;

import com.kovil.analytics.api.AnalyticsDtos.AdminKpis;
import com.kovil.analytics.api.AnalyticsDtos.FunnelReport;
import com.kovil.analytics.api.AnalyticsDtos.FunnelStep;
import com.kovil.analytics.api.AnalyticsDtos.IntakeBatch;
import com.kovil.analytics.api.AnalyticsDtos.NationalityReport;
import com.kovil.analytics.api.AnalyticsDtos.NationalityShare;
import com.kovil.analytics.api.AnalyticsDtos.OpsDay;
import com.kovil.analytics.api.AnalyticsDtos.SellerDay;
import com.kovil.analytics.api.AnalyticsDtos.SellerKpis;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consent-gated client intake and read-only KPI queries. */
@Service
public class AnalyticsService {

  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

  private final EventRepository events;
  private final KpiRepository kpis;
  private final NationalityRepository nationalities;

  public AnalyticsService(
      EventRepository events, KpiRepository kpis, NationalityRepository nationalities) {
    this.events = events;
    this.kpis = kpis;
    this.nationalities = nationalities;
  }

  @Transactional
  public void intake(IntakeBatch batch) {
    for (IntakePolicy.ValidEvent e : IntakePolicy.validate(batch)) {
      events.insertClient(e.type(), e.anonId(), e.clickId(), e.productId());
    }
  }

  public SellerKpis sellerKpis(long sellerId, LocalDate from, LocalDate to) {
    DateRange range = DateRange.resolve(from, to, today());
    List<SellerDay> daily = kpis.sellerDaily(sellerId, range);
    long orders = 0;
    long gmv = 0;
    long views = 0;
    long carts = 0;
    for (SellerDay d : daily) {
      orders += d.orders();
      gmv += d.gmvKrw();
      views += d.productViews();
      carts += d.addToCarts();
    }
    Double conversion = views == 0 ? null : (double) orders / views;
    return new SellerKpis(range.from(), range.to(), orders, gmv, views, carts, conversion, daily);
  }

  /** Steps always come back in funnel order, with zeros for steps that had no events. */
  public FunnelReport funnel(LocalDate from, LocalDate to) {
    DateRange range = DateRange.resolve(from, to, today());
    List<FunnelStep> found = kpis.funnelTotals(range);
    List<FunnelStep> steps = new ArrayList<>();
    for (EventType type : EventType.values()) {
      steps.add(
          found.stream()
              .filter(s -> s.eventType().equals(type.name()))
              .findFirst()
              .orElse(new FunnelStep(type.name(), 0, 0)));
    }
    List<OpsDay> ops = kpis.opsDaily(range);
    return new FunnelReport(range.from(), range.to(), steps, ops);
  }

  /** Declared-nationality sign-up share for the range; highlights shares above 10%. */
  public NationalityReport nationality(LocalDate from, LocalDate to) {
    DateRange range = DateRange.resolve(from, to, today());
    List<NationalityShare> rows =
        SignupShare.compute(nationalities.totalsBetween(range.from(), range.to()));
    return new NationalityReport(range.from(), range.to(), SignupShare.totalDeclared(rows), rows);
  }

  /** Staff dashboard KPIs for the current Seoul day. */
  @Transactional(readOnly = true)
  public AdminKpis adminKpis() {
    LocalDate today = today();
    Instant dayStart = today.atStartOfDay(SEOUL).toInstant();
    KpiRepository.AdminCounts counts = kpis.adminCounts(dayStart);
    long paidGmv =
        kpis.opsDaily(new DateRange(today, today)).stream().mapToLong(OpsDay::paidGmvKrw).sum();
    return new AdminKpis(
        counts.pendingProducts(),
        counts.liveProducts(),
        counts.pendingSellers(),
        counts.activeUsers(),
        counts.newSignups(),
        paidGmv);
  }

  private static LocalDate today() {
    return LocalDate.now(SEOUL);
  }
}
