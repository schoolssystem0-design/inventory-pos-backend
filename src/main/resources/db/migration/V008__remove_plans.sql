-- V008: shop plans are gone. The super admin sets each shop's price, billing cycle and setup fee on its own
-- subscription when the shop is set up, so there is no plan table, no plan limits and no plan-gated modules.

-- Modules a plan had switched off go back on as the shop type intends.
UPDATE shop_module SET enabled = TRUE, source = 'TYPE', changed_at = now() WHERE source = 'PLAN';
ALTER TABLE shop_module DROP CONSTRAINT IF EXISTS shop_module_source_check;
ALTER TABLE shop_module ADD CONSTRAINT shop_module_source_check CHECK (source IN ('TYPE', 'OVERRIDE'));

ALTER TABLE subscription DROP COLUMN pending_plan_id;
ALTER TABLE subscription DROP COLUMN pending_cycle;
ALTER TABLE subscription DROP COLUMN plan_id;
ALTER TABLE subscription_invoice DROP COLUMN plan_id;
ALTER TABLE shop DROP COLUMN plan_id;

DROP TABLE plan;
