-- V10353 C-28: reviewer usual size (snapshot from the reviewer's fit profile, shown with opt-in body info) and the
-- "Point-rewarded review" flag, set when loyalty grants the review earn (ReviewEvents.ReviewRewarded).
SET lock_timeout = '3s';

ALTER TABLE review ADD COLUMN usual_size VARCHAR(20);
ALTER TABLE review ADD COLUMN points_rewarded BOOLEAN NOT NULL DEFAULT false;
