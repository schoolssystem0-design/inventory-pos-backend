-- Mobile shops do not use repair job cards: take them out of the type's defaults and off for existing mobile shops.
UPDATE shop_type SET default_modules = array_remove(default_modules, 'repairs'),
                     description = 'Mobile phones and accessories: IMEI tracking, used phones, warranty'
WHERE type_key = 'mobile';

UPDATE shop_module SET enabled = FALSE, changed_at = now()
WHERE module_key = 'repairs' AND source = 'TYPE'
  AND shop_id IN (SELECT s.id FROM shop s JOIN shop_type t ON t.id = s.shop_type_id WHERE t.type_key = 'mobile');
