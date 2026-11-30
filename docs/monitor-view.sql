-- cas-app: who opened a system monitor transaction, and when.
-- One row each time a user opens a transaction from the monitor drawer, the home page or Ctrl+K.
-- Review first, then run on the test database, then production. Until it exists, cas-app only logs a warning.

CREATE TABLE IF NOT EXISTS xxxSysMonitorView (
    sUserIDxx VARCHAR(12)  NOT NULL COMMENT 'user who opened it (xxxSysUser.sUserIDxx)',
    dViewedxx DATETIME     NOT NULL COMMENT 'when (server time)',
    sSysMnuCd VARCHAR(10)  NOT NULL COMMENT 'monitor (xxxSysMenuMonitor.sSysMnuCd)',
    sTransNox VARCHAR(191) NOT NULL COMMENT 'the monitor''s transaction key (a JSON key for Pending Bills)',
    sDisplayx VARCHAR(255) NULL     COMMENT 'the line the user clicked',
    sBranchCd VARCHAR(10)  NULL     COMMENT 'user''s branch',
    sIndstCdx VARCHAR(10)  NULL     COMMENT 'industry shown in cas-app',
    sCompnyID VARCHAR(10)  NULL     COMMENT 'company shown in cas-app',
    dDueDatex DATE         NULL     COMMENT 'due date shown, when the monitor has one',
    cUrgentxx CHAR(1)      NOT NULL DEFAULT '0' COMMENT '2 past due, 1 due soon, 0 not urgent',
    cSourcexx CHAR(1)      NOT NULL DEFAULT 'D' COMMENT 'D monitor drawer, H home page, S Ctrl+K search',
    PRIMARY KEY (sUserIDxx, dViewedxx, sSysMnuCd, sTransNox),
    KEY idx_transaction (sSysMnuCd, sTransNox),
    KEY idx_viewed (dViewedxx)
);

-- Example: who opened past-due items in November 2026
-- SELECT v.dViewedxx, u.sLogNamex, v.sDisplayx, v.dDueDatex
--   FROM xxxSysMonitorView v LEFT JOIN xxxSysUser u ON u.sUserIDxx = v.sUserIDxx
--  WHERE v.cUrgentxx = '2' AND v.dViewedxx >= '2026-11-01' AND v.dViewedxx < '2026-12-01'
--  ORDER BY v.dViewedxx;
