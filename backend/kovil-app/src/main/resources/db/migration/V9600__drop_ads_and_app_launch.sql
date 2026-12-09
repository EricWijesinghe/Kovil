-- ADR-065/066 scope removal: ads and the app launch ad leave every phase (no ad platform, no live).
-- Drops the ad tables, their permissions and the kill flag. system_settings ads.* rows stay because
-- setting_history references them; the catalog no longer exposes them.
-- Irreversible for ad data: export ad_* and app_launch_* first if any rows matter.

DELETE FROM role_permission WHERE permission IN ('ad:manage', 'ad:review', 'ads:seller:manage', 'ads:seller:read');
DELETE FROM permission WHERE code IN ('ad:manage', 'ad:review', 'ads:seller:manage', 'ads:seller:read');

DROP TABLE IF EXISTS ad_conversion, ad_event, ad_serve, ad_creative, ad_flight, ad_campaign;
DROP TABLE IF EXISTS app_launch_event, app_launch_ad;

DELETE FROM feature_flag WHERE key = 'kill.ads';
DELETE FROM feature_check WHERE key = 'ads.enabled';
