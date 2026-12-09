-- Question topic chip on Ask the community (C-20). Null for OOTD posts and for questions saved before this column.
ALTER TABLE community_post ADD COLUMN topic TEXT
    CHECK (topic IN ('SIZE', 'STYLING', 'SKIN_TYPE', 'OTHER'));
