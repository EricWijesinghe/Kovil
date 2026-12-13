package com.kovil.system.registry;

import static com.kovil.system.registry.SettingSpec.Applies.CACHE_TTL;
import static com.kovil.system.registry.SettingSpec.Applies.INSTANT;
import static com.kovil.system.registry.SettingSpec.Applies.REBUILD;
import static com.kovil.system.registry.SettingSpec.Applies.RESTART;
import static com.kovil.system.registry.SettingSpec.DangerDirection.DOWN;
import static com.kovil.system.registry.SettingSpec.DangerDirection.NONE;
import static com.kovil.system.registry.SettingSpec.DangerDirection.UP;

import com.kovil.shared.security.Role;
import com.kovil.system.registry.SettingSpec.Applies;
import com.kovil.system.registry.SettingSpec.DangerDirection;
import com.kovil.system.registry.SettingSpec.Scope;
import com.kovil.system.registry.SettingSpec.Type;
import com.kovil.system.registry.SettingSpec.Widget;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * Compiled setting specs (control-center-spec.md section 2). Group is the key prefix unless a row
 * sets it. Critical keys are DEVELOPER-only; the rest are editable by ADMIN and DEVELOPER.
 */
public final class SettingCatalog {

  private static final String ALL_WEEKDAYS = "[\"mon\",\"tue\",\"wed\",\"thu\",\"fri\"]";
  private static final String CIDR = "^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}/\\d{1,2}$";
  private static final String HEX = "^#[0-9A-Fa-f]{6}$";
  private static final String EMAIL_OR_EMPTY = "^$|^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";
  // https, a DNS host with a letter TLD (no userinfo, IP literal or localhost), optional port/path.
  private static final String HTTPS_OR_EMPTY =
      "^$|^https://([A-Za-z0-9-]+\\.)+[A-Za-z]{2,63}(:[0-9]{2,5})?(/[A-Za-z0-9._~%!$&'()*+,;=:@/-]*)?$";
  private static final String PHONE_OR_EMPTY = "^$|^[0-9+()\\- ]{1,20}$";
  private static final String WEEKDAY = "^(mon|tue|wed|thu|fri|sat|sun)$";
  private static final String LOCALE = "^[a-z]{2}(-[A-Za-z]{2,4})?$";
  private static final String ROLE_NAME = "^(ADMIN|DEVELOPER|SELLER|CUSTOMER)$";

  private static final List<Def> DEFS =
      List.of(
          // legacy keys read by ops, live config and fx (kept as-is)
          bool("payments.enabled", true).crit().dir(DOWN),
          bool("sms.enabled", true).crit().dir(DOWN),
          bool("signup.enabled", true).crit().dir(DOWN),
          bool("review.autoApprove", false).crit().dir(UP),
          integer("otp.maxPerHour", 5, 1, 1000).crit().dir(UP),
          json("otp.allowedCountryCodes", "[82]").crit().dir(UP),
          integer("otp.globalMaxPerHour", 3000, 1, 100_000).crit().dir(UP),
          integer("orders.unpaidTtlMinutes", 15, 5, 1440).crit().dir(DOWN),
          integer("orders.maxOpenPerUser", 3, 1, 100).crit().dir(UP),
          integer("orders.auto_confirm_days", 7, 0, 90),
          integer("pricing.reference_window_days", 30, 1, 365),
          money("refund.staffLimitKrw", 50_000, 0, 1_000_000).dir(UP),
          money("shipping.feeKrw", 3_000, 0, 30_000).dir(UP),
          money("shipping.freeOverKrw", 30_000, 0, 1_000_000).dir(UP),
          text("notify.quiet_start", "21:00", 5).crit(),
          text("notify.quiet_end", "08:00", 5).crit(),
          bool("notify.push.enabled", false).crit().dir(UP),
          bool("notify.alimtalk.enabled", false).crit().dir(UP),
          bool("points.enabled", false).crit().dir(UP),
          bool("coupons.enabled", false).crit().dir(UP),
          bool("referral.enabled", false).crit().dir(UP),
          bool("settlement.enabled", false).crit().dir(UP),
          bool("fx.enabled", true).dir(DOWN),
          choice("fx.source", "disabled", "disabled", "ecos").crit(),
          integer("fx.spread_bps", 0, 0, 1000).crit(),
          integer("fx.max_age_hours", 96, 1, 720).dir(UP),

          // 2.1 store and branding
          text("store.name", "KOVIL", 60).in("store").applies(CACHE_TTL),
          text("store.support_email", "", 254).in("store").pattern(EMAIL_OR_EMPTY),
          text("store.support_phone", "", 20).in("store").pattern(PHONE_OR_EMPTY),
          // Company brand (logo/colour guide): black primary, KOVIL pink action. No glass preset.
          text("brand.primary_color", "#111111", 7)
              .in("store")
              .pattern(HEX)
              .widget(Widget.COLOR)
              .applies(CACHE_TTL),
          text("brand.action_color", "#FF3E8A", 7)
              .in("store")
              .pattern(HEX)
              .widget(Widget.COLOR)
              .applies(CACHE_TTL),
          bool("brand.contrast_check", true).in("store").crit(),
          text("brand.logo_asset_id", "", 64).in("store").applies(CACHE_TTL),
          choice("brand.theme_preset", "plain", "plain").in("store").applies(CACHE_TTL),
          // App customization served by GET /v1/public/app-config (developer console branding).
          // The default logo is the locked bundled asset; brand.logo_asset_id overrides it.
          link("brand.social.instagram"),
          link("brand.social.youtube"),
          link("brand.social.tiktok"),
          link("brand.social.x"),
          link("brand.social.facebook"),
          link("brand.social.kakao_channel"),
          link("brand.social.blog"),
          link("app.store.ios_url"),
          link("app.store.android_url"),
          text("store.support_hours", "", 80).in("store").applies(CACHE_TTL),
          link("store.support_kakao_url"),
          link("legal.terms_url"),
          link("legal.privacy_url"),
          link("legal.seller_terms_url"),
          text("legal.company_name", "", 80).in("store").applies(CACHE_TTL),
          text("legal.ceo_name", "", 40).in("store").applies(CACHE_TTL),
          text("legal.business_reg_no", "", 20)
              .in("store")
              .pattern("^$|^[0-9]{3}-[0-9]{2}-[0-9]{5}$")
              .applies(CACHE_TTL),
          text("legal.mail_order_no", "", 40).in("store").applies(CACHE_TTL),
          text("legal.address", "", 200).in("store").applies(CACHE_TTL),

          // 2.2 catalog
          integer("catalog.max_images_per_listing", 10, 1, 20),
          integer("catalog.max_variants", 100, 1, 500),
          bool("catalog.require_size_chart", false),
          integer("catalog.auto_hide_oos_days", 0, 0, 365).dir(UP),
          integer("catalog.feed_explore_every", 5, 2, 20).in("catalog"),
          integer("catalog.category_tree_version", 1, 1, 1_000_000)
              .crit()
              .readOnly()
              .applies(REBUILD),

          // 2.3 checkout and payment providers
          bool("checkout.enabled", true).crit().dir(DOWN),
          integer("checkout.payment_request_hours", 48, 1, 720).dir(DOWN),
          choice("checkout.deposit_mode", "full", "full", "percent"),
          integer("checkout.deposit_percent", 10, 1, 100),
          bool("checkout.guest_allowed", true).dir(DOWN),
          money("checkout.min_order_krw", 0, 0, 1_000_000).dir(UP),
          choice("payments.provider.primary", "portone", "toss", "portone", "other")
              .crit()
              .applies(RESTART),
          choice("payments.provider.fallback", "none", "none", "toss", "portone", "other").crit(),
          secret("payments.webhook_secret_ref").crit().applies(RESTART),
          bool("payments.auto_refund", false).crit(),

          // 2.4 shipping and carriers
          money("shipping.free_threshold_krw", 50_000, 0, 1_000_000).dir(UP),
          money("shipping.base_fee_krw", 3_000, 0, 30_000).dir(UP),
          money("shipping.island_surcharge_krw", 5_000, 0, 50_000).dir(UP),
          text("shipping.carrier.primary", "", 40).crit().pattern("^[a-z_]{0,40}$"),
          integer("shipping.dispatch_cutoff_hour", 14, 0, 23),
          json("shipping.dispatch_days", ALL_WEEKDAYS).pattern(WEEKDAY),

          // 2.5 returns policy
          integer("returns.window_days", 7, 0, 90).dir(DOWN),
          bool("returns.require_photo", true).dir(DOWN),
          money("returns.auto_approve_under_krw", 0, 0, 200_000).dir(UP),
          money("returns.return_fee_krw", 3_000, 0, 30_000).dir(UP),

          // 2.6 promotions, coupons, points
          integer("promo.max_discount_pct", 50, 1, 90).dir(UP).tighten(),
          integer("promo.stack_limit", 2, 1, 5).dir(DOWN),
          integer("points.earn_pct", 1, 0, 10).in("promo").dir(UP),
          integer("points.max_redeem_pct_of_order", 30, 0, 100).in("promo").dir(UP),
          integer("points.adjust_max", 100_000, 1, 1_000_000).in("promo").crit().dir(UP).tighten(),
          integer("coupon.default_expiry_days", 30, 1, 365).in("promo"),
          // Read by PromoService: ONE_PER_FUNDING allows one platform and one seller coupon per
          // order.
          choice("coupon.stacking_mode", "ONE_PER_FUNDING", "ONE_PER_FUNDING", "ALLOW_DUPLICATES")
              .in("promo")
              .dir(DOWN),

          // 2.8 notifications
          bool("notify.channel.push", true).dir(DOWN),
          bool("notify.channel.sms", false).crit(),
          bool("notify.channel.email", true).dir(DOWN),
          integer("notify.max_per_day", 4, 1, 20).dir(UP),

          // 2.9 i18n
          choice("i18n.default_locale", "ko", "ko", "en").crit().applies(CACHE_TTL),
          json("i18n.enabled_locales", "[\"ko\",\"en\"]")
              .dir(DOWN)
              .applies(CACHE_TTL)
              .pattern(LOCALE),
          json("i18n.fallback_chain", "[\"en\",\"ko\"]").crit().applies(CACHE_TTL).pattern(LOCALE),
          bool("i18n.mt_enabled", false),

          // 2.10 search and recommendations
          choice("search.default_sort", "relevance", "relevance", "new", "price_asc", "price_desc"),
          integer("search.synonym_set_version", 1, 1, 1_000_000).readOnly().applies(REBUILD),
          decimal("search.boost.recency", "1.0", "0.0", "3.0"),
          decimal("search.boost.seller_quality", "1.0", "0.0", "3.0"),
          bool("reco.enabled", true).dir(DOWN),
          integer("reco.max_items", 20, 4, 60),

          // 2.11 AI
          bool("ai.enabled", false).crit().dir(DOWN),
          money("ai.monthly_budget_krw", 100_000, 0, 2_000_000)
              .crit()
              .dir(UP)
              .requires("ai.enabled"),
          integer("ai.per_user_daily_calls", 20, 0, 200).dir(UP),
          integer("ai.budget_warn_pct", 80, 50, 100),
          bool("ai.hard_stop_on_budget", true).crit().dir(DOWN),
          // KRW per 1M tokens per priced model slug (see AI_MODEL_CHOICES). Placeholder defaults:
          // DEVELOPER must confirm against the vendor price list before enabling features.
          integer("ai.price.claude_opus.input_krw_per_mtok", 22_000, 0, 10_000_000).crit().dir(UP),
          integer("ai.price.claude_opus.output_krw_per_mtok", 110_000, 0, 10_000_000)
              .crit()
              .dir(UP),
          integer("ai.price.claude_haiku.input_krw_per_mtok", 1_100, 0, 10_000_000).crit().dir(UP),
          integer("ai.price.claude_haiku.output_krw_per_mtok", 5_500, 0, 10_000_000).crit().dir(UP),
          integer("ai.price.titan_embed.input_krw_per_mtok", 30, 0, 10_000_000).crit().dir(UP),

          // 2.12 trust and safety
          integer("trust.review_report_threshold", 3, 1, 50).dir(UP).tighten(),
          bool("trust.auto_hide_on_reports", true).dir(DOWN),
          integer("trust.listing_appeal_days", 7, 1, 30).dir(DOWN),
          integer("trust.seller_suspend_threshold", 10, 1, 100).crit().dir(UP).tighten(),

          // 2.13 fraud rules
          integer("fraud.velocity_orders_per_hour", 10, 1, 100).crit().dir(UP),
          integer("fraud.new_account_hold_hours", 24, 0, 168).crit().dir(DOWN),
          choice("fraud.block_mode", "review", "observe", "review", "block").crit().dir(DOWN),
          integer("fraud.review_score", 50, 1, 100).crit().dir(UP),
          integer("fraud.block_score", 80, 1, 100)
              .crit()
              .dir(UP)
              .order("fraud.review_score", OrderRule.Relation.GT),

          // 2.14 seller policies and payouts
          decimal("seller.commission_pct", "10", "0", "50").crit().dir(UP).scope(Scope.SELLER),
          money("seller.listing_fee_krw", 0, 0, 10_000).crit().dir(UP),
          choice("seller.payout_schedule", "weekly", "daily", "weekly", "monthly").crit(),
          money("seller.payout_min_krw", 10_000, 0, 1_000_000).crit().dir(UP),
          integer("seller.payout_hold_days", 7, 0, 60).crit().dir(DOWN).scope(Scope.SELLER),
          bool("seller.verification_required", true).crit().dir(DOWN),

          // 2.15 security
          bool("security.mfa_required_admin", true).crit().dir(DOWN),
          integer("security.session_idle_minutes", 60, 5, 43_200).crit().dir(UP),
          integer("security.session_max_hours", 168, 1, 720).crit().dir(UP),
          json("security.ip_allowlist_console", "[]")
              .crit()
              .dir(UP)
              .pattern(CIDR)
              .widget(Widget.CIDR_LIST),
          integer("security.rate_limit.auth_per_min", 20, 5, 200).crit().dir(UP).applies(RESTART),
          integer("security.rate_limit.api_per_min", 300, 30, 2000).crit().dir(UP).applies(RESTART),
          integer("security.password_min_len", 10, 8, 64).crit().dir(UP),

          // 2.16 maintenance and kill switches
          bool("ops.maintenance_on", false).crit(),
          text("ops.maintenance_message", "", 200).crit(),
          json("ops.maintenance_allow_roles", "[\"DEVELOPER\"]").crit().dir(UP).pattern(ROLE_NAME),
          bool("ops.read_only_mode", false).crit(),
          json("ops.disabled_features", "[]").crit(),

          // 2.17 app version gating
          semver("app.min_version.customer_ios", "1.0.0").in("app").crit().dir(UP),
          semver("app.min_version.customer_android", "1.0.0").in("app").crit().dir(UP),
          semver("app.min_version.customer_web", "1.0.0").in("app").crit().dir(UP),
          semver("app.latest_version.customer_ios", "1.0.0").in("app"),
          semver("app.latest_version.customer_android", "1.0.0").in("app"),
          semver("app.latest_version.customer_web", "1.0.0").in("app"),
          choice("app.force_update_mode", "soft", "soft", "hard").in("app").crit().dir(UP),

          // 2.18 integrations: every write is critical. Secret kinds take a change request
          // (IntegrationSecrets); their values never reach system_settings.
          bool("integrations.toss.enabled", true).crit(),
          choice("integrations.toss.mode", "test", "test", "live").crit(),
          text("integrations.toss.client_key", "", 120).crit(),
          secret("integrations.toss.secret_key").crit(),
          secret("integrations.toss.webhook_secret").crit(),
          secret("integrations.toss.payout_secret_key").crit(),
          secret("integrations.toss.payout_security_key").crit(),
          bool("integrations.solapi.enabled", true).crit(),
          secret("integrations.solapi.api_key").crit(),
          secret("integrations.solapi.api_secret").crit(),
          text("integrations.solapi.sender", "", 20).pattern(PHONE_OR_EMPTY).crit(),
          text("integrations.solapi.pf_id", "", 64).crit(),
          json("integrations.solapi.template_codes", "{}").crit(),
          bool("integrations.juso.enabled", true).crit(),
          secret("integrations.juso.confm_key").crit(),
          bool("integrations.maps.enabled", true).crit(),
          secret("integrations.maps.kakao_api_key").crit(),
          bool("integrations.kakao_login.enabled", false).crit(),
          text("integrations.kakao_login.client_id", "", 64).crit(),
          secret("integrations.kakao_login.client_secret").crit(),
          bool("integrations.google_login.enabled", false).crit(),
          // One OAuth client per platform: Google does not accept a custom scheme for native
          // clients.
          text("integrations.google_login.client_id", "", 128).crit(),
          text("integrations.google_login.ios_client_id", "", 128).crit(),
          text("integrations.google_login.android_client_id", "", 128).crit(),
          bool("integrations.apple_login.enabled", false).crit(),
          text("integrations.apple_login.client_id", "", 128).crit(),
          // Bot check for sign-in. site_key is public (served in app-config); secret_key stays
          // here.
          bool("integrations.turnstile.enabled", true).crit(),
          text("integrations.turnstile.site_key", "", 128).crit(),
          secret("integrations.turnstile.secret_key").crit(),
          // Text translation vendor; picked after the company's 100-sample quality check.
          bool("integrations.translation.enabled", true).crit(),
          choice("integrations.translation.provider", "none", "none", "deepl", "google").crit(),
          secret("integrations.translation.api_key").crit(),
          // SES sends with the task role; these are the sender identity values only.
          bool("integrations.email.enabled", true).crit(),
          text("integrations.email.from", "", 254).pattern(EMAIL_OR_EMPTY).crit(),
          text("integrations.email.reply_to", "", 254).pattern(EMAIL_OR_EMPTY).crit(),
          text("integrations.email.configuration_set", "", 64).crit(),
          // S3 with the task role; the bucket stays infra config (moving it would orphan media).
          bool("integrations.storage.enabled", true).crit(),
          text("integrations.storage.public_base_url", "", 255).pattern(HTTPS_OR_EMPTY).crit(),
          // Expo push; access_token is needed once Expo enhanced push security is on.
          bool("integrations.push.enabled", true).crit(),
          secret("integrations.push.access_token").crit(),
          // Delivery Tracker (tracker.delivery) waybill polling; client_id is not secret.
          bool("integrations.delivery_tracker.enabled", true).crit(),
          text("integrations.delivery_tracker.client_id", "", 128).crit(),
          secret("integrations.delivery_tracker.client_secret").crit(),
          // PG contract rate in basis points as digits; "" = not set (fee screen shows "-").
          // Non-secret. Preferred write path: fee-policy endpoint (FEE_POLICY_MANAGE).
          text("fees.pg.tossContractRateBp", "", 4).in("integrations").pattern("^$|^[0-9]{1,4}$"),

          // 2.19 retention, privacy, observability
          integer("data.retention.logs_days", 90, 7, 730).crit().dir(UP),
          integer("data.retention.orphan_upload_days", 30, 7, 365).dir(UP),
          integer("data.retention.deleted_account_days", 365, 30, 1825).crit().dir(UP),
          text("data.privacy_officer", "", 80),
          json("obs.alert_channels", "[]"),
          decimal("obs.error_rate_alert_pct", "2.0", "0.1", "50").in("data").dir(UP),
          json("obs.quiet_hours", "{\"start\":22,\"end\":8}").in("data"),
          bool("obs.install_version_report_enabled", true).in("data").crit().dir(DOWN));

  /**
   * Parameterised families (spec 2.8, 2.11, 2.13): one row per id, generated from the lists here.
   */
  private static final List<String> TEMPLATE_IDS =
      List.of(
          "order_placed",
          "payment_confirmed",
          "order_shipped",
          "order_delivered",
          "price_protection_available",
          "qna_answered",
          "marketing_notice");

  private static final List<String> LOCALES = List.of("ko", "en");
  private static final List<String> AI_FEATURES =
      List.of("categorization", "search", "support", "seller_assist", "ops_brief");

  /**
   * Model slugs a feature may pin ("default" = configured chat model). Price keys use the same
   * slugs.
   */
  private static final String[] AI_MODEL_CHOICES = {"default", "claude_opus", "claude_haiku"};

  /** Fraud signal codes from RiskRules. Thresholds exist only for the count-based signals. */
  private static final List<String> FRAUD_SIGNALS =
      List.of(
          "velocity_high",
          "velocity_elevated",
          "device_reuse_high",
          "device_reuse_elevated",
          "ip_reuse_high",
          "new_account_high_value",
          "geo_mismatch",
          "coupon_abuse");

  private static final java.util.Map<String, Integer> FRAUD_THRESHOLDS =
      java.util.Map.of(
          "velocity_high",
          5,
          "velocity_elevated",
          3,
          "device_reuse_high",
          3,
          "device_reuse_elevated",
          2,
          "ip_reuse_high",
          5);

  /**
   * Keys whose every write also needs this fee authority and a fresh step-up (fee endpoint is the
   * primary path).
   */
  public static final java.util.Map<String, String> FEE_MANAGED =
      java.util.Map.of("fees.pg.tossContractRateBp", "settlement:fee:manage");

  public static final List<SettingSpec> ALL =
      java.util.stream.Stream.concat(DEFS.stream(), families().stream()).map(Def::build).toList();

  private static List<Def> families() {
    List<Def> out = new java.util.ArrayList<>();
    for (String id : TEMPLATE_IDS) {
      for (String locale : LOCALES) {
        out.add(
            text("notify.template." + id + "." + locale, "", 500).in("notify").scope(Scope.LOCALE));
      }
    }
    for (String signal : FRAUD_SIGNALS) {
      String prefix = "fraud.rule." + signal;
      out.add(bool(prefix + ".enabled", true).in("fraud").crit().dir(DOWN));
      Integer threshold = FRAUD_THRESHOLDS.get(signal);
      if (threshold != null) {
        out.add(integer(prefix + ".threshold", threshold, 1, 100).in("fraud").crit().dir(UP));
      }
    }
    for (String feature : AI_FEATURES) {
      String prefix = "ai.features." + feature;
      out.add(bool(prefix + ".enabled", false).in("ai").dir(DOWN).requires("ai.enabled"));
      out.add(
          money(prefix + ".budget_krw", 0, 0, 2_000_000).in("ai").dir(UP).requires("ai.enabled"));
      out.add(choice(prefix + ".model", "default", AI_MODEL_CHOICES).in("ai").crit());
    }
    for (String signal : FRAUD_SIGNALS) {
      out.add(
          decimal("fraud.rule." + signal + ".weight", "1.0", "0", "10").in("fraud").crit().dir(UP));
    }
    return out;
  }

  private SettingCatalog() {}

  /** Builder for one row. Defaults: non-critical, no danger direction, INSTANT, GLOBAL. */
  private static final class Def {
    private final String key;
    private final Type type;
    private final JsonNode def;
    private BigDecimal min;
    private BigDecimal max;
    private Integer maxChars;
    private List<String> choices;
    private String group;
    private String pattern;
    private Widget widget;
    private String requires;
    private Scope scope = Scope.GLOBAL;
    private DangerDirection dir = NONE;
    private Applies applies = INSTANT;
    private boolean critical;
    private boolean tighten;
    private boolean readOnly;
    private OrderRule order;

    private Def(String key, Type type, JsonNode def) {
      this.key = key;
      this.type = type;
      this.def = def;
      this.group = key.substring(0, key.indexOf('.'));
    }

    Def crit() {
      critical = true;
      return this;
    }

    Def dir(DangerDirection d) {
      dir = d;
      return this;
    }

    Def applies(Applies a) {
      applies = a;
      return this;
    }

    Def in(String g) {
      group = g;
      return this;
    }

    Def scope(Scope s) {
      scope = s;
      return this;
    }

    Def pattern(String p) {
      pattern = p;
      return this;
    }

    Def widget(Widget w) {
      widget = w;
      return this;
    }

    Def requires(String key) {
      requires = key;
      return this;
    }

    Def tighten() {
      tighten = true;
      return this;
    }

    Def readOnly() {
      readOnly = true;
      return this;
    }

    Def order(String other, OrderRule.Relation relation) {
      order = new OrderRule(other, relation);
      return this;
    }

    SettingSpec build() {
      Set<Role> editors = critical ? Set.of(Role.DEVELOPER) : Set.of(Role.ADMIN, Role.DEVELOPER);
      return new SettingSpec(
          key, group, type, min, max, maxChars, choices, def, scope, editors, critical, dir,
          tighten, applies, readOnly, requires, order, pattern, widget);
    }
  }

  private static Def bool(String key, boolean def) {
    return new Def(key, Type.BOOL, SettingJson.of(def));
  }

  private static Def integer(String key, long def, long min, long max) {
    return range(new Def(key, Type.INT, SettingJson.of(def)), min, max);
  }

  private static Def money(String key, long def, long min, long max) {
    return range(new Def(key, Type.MONEY_KRW, SettingJson.of(def)), min, max);
  }

  private static Def decimal(String key, String def, String min, String max) {
    Def d = new Def(key, Type.DECIMAL, SettingJson.of(new BigDecimal(def)));
    d.min = new BigDecimal(min);
    d.max = new BigDecimal(max);
    return d;
  }

  private static Def range(Def d, long min, long max) {
    d.min = BigDecimal.valueOf(min);
    d.max = BigDecimal.valueOf(max);
    return d;
  }

  /** Public https link in the store group (branding, store and legal URLs). */
  private static Def link(String key) {
    return text(key, "", 255).in("store").pattern(HTTPS_OR_EMPTY).applies(CACHE_TTL);
  }

  private static Def text(String key, String def, int maxChars) {
    Def d = new Def(key, Type.TEXT, SettingJson.of(def));
    d.maxChars = maxChars;
    return d;
  }

  private static Def choice(String key, String def, String... choices) {
    Def d = new Def(key, Type.ENUM, SettingJson.of(def));
    d.choices = List.of(choices);
    return d;
  }

  private static Def json(String key, String def) {
    return new Def(key, Type.JSON, SettingJson.parse(def));
  }

  private static Def semver(String key, String def) {
    return new Def(key, Type.SEMVER, SettingJson.of(def));
  }

  private static Def secret(String key) {
    return new Def(key, Type.SECRET_REF, SettingJson.of(""));
  }
}
