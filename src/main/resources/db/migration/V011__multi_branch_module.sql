-- Extra branches become a module the super admin switches on per shop. Existing shops keep adding branches.
-- New shops get it only when created with more than one branch, or when the super admin enables it.
INSERT INTO shop_module (shop_id, module_key, enabled, source)
SELECT id, 'multi_branch', TRUE, 'TYPE' FROM shop
ON CONFLICT (shop_id, module_key) DO NOTHING;
