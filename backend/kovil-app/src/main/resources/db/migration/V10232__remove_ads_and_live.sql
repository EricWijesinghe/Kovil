-- ADR-065/066: ads and live removed for good. Drops the ad platform (V20) and the app launch ad (V90) tables,
-- their permissions, and the kill switch and flag rows that gated them. Config SSE (system/live) is not live shopping and stays.

DROP TABLE IF EXISTS ad_conversion, ad_event, ad_serve, ad_creative, ad_flight, ad_campaign,
    app_launch_event, app_launch_ad CASCADE;

DELETE FROM role_permission WHERE permission IN ('ad:manage', 'ad:review', 'ads:seller:manage', 'ads:seller:read');
DELETE FROM permission WHERE code IN ('ad:manage', 'ad:review', 'ads:seller:manage', 'ads:seller:read');

DELETE FROM feature_flag WHERE key = 'kill.ads';
DELETE FROM system_settings WHERE key = 'ads.enabled';
