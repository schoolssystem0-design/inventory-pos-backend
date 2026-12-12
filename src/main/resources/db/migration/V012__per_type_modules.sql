-- Offer each shop type only the optional features that suit its trade. Standard (default) features are unchanged,
-- and no shop's own switches (shop_module) are touched. 'general' keeps the full list.
UPDATE shop_type SET offered_modules = '{installments,variants,promotions,loyalty,multi_till,bundles,sms}'
WHERE type_key = 'mobile';
UPDATE shop_type SET offered_modules = '{batches,quotations,delivery,bundles,sms}'
WHERE type_key = 'super_store';
UPDATE shop_type SET offered_modules = '{promotions,loyalty,delivery,sms}'
WHERE type_key = 'medical';
UPDATE shop_type SET offered_modules = '{pack_units,multi_till,delivery,bundles,sms}'
WHERE type_key = 'garments';
UPDATE shop_type SET offered_modules = '{repairs,used_buyback,promotions,loyalty,multi_till,bundles,sms}'
WHERE type_key = 'electronics';
UPDATE shop_type SET offered_modules = '{serials,warranty,variants,weighed,promotions,multi_till,bundles,sms}'
WHERE type_key = 'hardware';
UPDATE shop_type SET offered_modules = '{pack_units,multi_till,bundles,sms}'
WHERE type_key = 'cosmetics';
UPDATE shop_type SET offered_modules = '{pack_units,promotions,loyalty,multi_till,delivery,sms}'
WHERE type_key = 'books';
UPDATE shop_type SET offered_modules = '{serials,warranty,pack_units,promotions,multi_till,delivery,bundles,sms}'
WHERE type_key = 'auto_parts';
UPDATE shop_type SET offered_modules = '{loyalty,sms,weighed,pack_units,batches}'
WHERE type_key = 'fast_food';
