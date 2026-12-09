-- A-20: the reported-post queue for staff, most reported first.
CREATE INDEX community_post_reported ON community_post (report_count DESC, id DESC)
    WHERE report_count > 0 AND status <> 'DELETED';
