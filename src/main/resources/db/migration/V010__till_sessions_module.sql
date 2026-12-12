-- Opening and closing the till each shift becomes a module the super admin can switch off for a shop.
-- Every existing shop keeps it on, and every shop type has it on by default.
INSERT INTO shop_module (shop_id, module_key, enabled, source)
SELECT id, 'till_sessions', TRUE, 'TYPE' FROM shop
ON CONFLICT (shop_id, module_key) DO NOTHING;

UPDATE shop_type SET default_modules = array_append(default_modules, 'till_sessions')
WHERE NOT ('till_sessions' = ANY (default_modules));

-- With the module off the shop never opens a till: sales go into a session the system opens and rolls over by itself.
ALTER TABLE till_session ADD COLUMN auto BOOLEAN NOT NULL DEFAULT FALSE;
