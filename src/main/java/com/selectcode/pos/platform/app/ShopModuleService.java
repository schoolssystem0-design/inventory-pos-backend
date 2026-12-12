package com.selectcode.pos.platform.app;

import com.selectcode.pos.shared.features.ModuleKey;
import com.selectcode.pos.shared.features.ShopFeatures;
import com.selectcode.pos.shared.security.CurrentActor;
import com.selectcode.pos.shared.security.ActorType;
import com.selectcode.pos.shared.tenant.TenantContext;
import java.sql.Array;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Module switches per shop (docs/requirements/SHOP-TYPES-AND-MODULES.md §1) Switches are cached per shop
 * and evicted whenever they change.
 */
@Service
public class ShopModuleService implements ShopFeatures {

	/**
	 * @param standard on by default for the shop type
	 * @param offered offered by the shop type (owner may switch it on)
	 */
	public record ModuleState(String key, String label, int phase, boolean enabled, String source, boolean standard,
			boolean offered, boolean ownerCanToggle) {
	}

	record TypeModules(Set<String> defaults, Set<String> offered) {
	}

	private final JdbcTemplate jdbc;

	private final Map<Long, Set<ModuleKey>> cache = new ConcurrentHashMap<>();

	ShopModuleService(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	// ------------------------------------------------------------------ ShopFeatures

	@Override
	public Set<ModuleKey> enabled() {
		return TenantContext.shopId().map(this::enabledFor).orElse(Set.of());
	}

	public Set<ModuleKey> enabledFor(long shopId) {
		return cache.computeIfAbsent(shopId, id -> {
			Set<ModuleKey> set = EnumSet.noneOf(ModuleKey.class);
			for (String key : jdbc.queryForList("select module_key from shop_module where shop_id = ? and enabled",
					String.class, id)) {
				ModuleKey.of(key).ifPresent(set::add);
			}
			return java.util.Collections.unmodifiableSet(set);
		});
	}

	// ------------------------------------------------------------------ state and changes

	public List<ModuleState> states(long shopId) {
		TypeModules type = typeModules(shopId);
		Map<String, Object[]> stored = new LinkedHashMap<>();
		jdbc.query("select module_key, enabled, source from shop_module where shop_id = ?", rs -> {
			stored.put(rs.getString(1), new Object[] { rs.getBoolean(2), rs.getString(3) });
		}, shopId);
		List<ModuleState> states = new ArrayList<>();
		for (ModuleKey module : ModuleKey.values()) {
			Object[] row = stored.get(module.key());
			boolean enabled = row != null && (Boolean) row[0];
			states.add(new ModuleState(module.key(), module.label(), module.phase(), enabled,
					row == null ? null : (String) row[1], type.defaults().contains(module.key()),
					type.offered().contains(module.key()), module.ownerCanToggle()));
		}
		return states;
	}

	/** Writes the type's defaults for a new shop (inside the creation transaction). */
	public Set<ModuleKey> initialise(long shopId, List<String> extra, List<String> removed) {
		TypeModules type = typeModules(shopId);
		Set<String> keys = new java.util.LinkedHashSet<>();
		keys.addAll(type.defaults());
		keys.addAll(type.offered());
		if (extra != null) {
			keys.addAll(extra);
		}
		for (String key : keys) {
			ModuleKey module = ModuleKey.of(key).orElse(null);
			if (module == null) {
				continue;
			}
			boolean wanted = (type.defaults().contains(key) || (extra != null && extra.contains(key)))
					&& (removed == null || !removed.contains(key));
			String source = extra != null && extra.contains(key) || removed != null && removed.contains(key) ? "OVERRIDE"
					: "TYPE";
			jdbc.update("""
					insert into shop_module (shop_id, module_key, enabled, source, changed_by) values (?, ?, ?, ?, ?)""",
					shopId, key, wanted, source, platformActor());
		}
		cache.remove(shopId);
		return enabledFor(shopId);
	}

	/** Switches modules on or off ({@code OVERRIDE}). */
	public Set<ModuleKey> set(long shopId, Map<String, Boolean> changes) {
		for (Map.Entry<String, Boolean> change : changes.entrySet()) {
			jdbc.update("""
					insert into shop_module (shop_id, module_key, enabled, source, changed_by, changed_at)
					values (?, ?, ?, 'OVERRIDE', ?, now())
					on conflict (shop_id, module_key) do update set enabled = excluded.enabled, source = 'OVERRIDE',
					  changed_by = excluded.changed_by, changed_at = now()""", shopId, change.getKey(), change.getValue(),
					platformActor());
		}
		cache.remove(shopId);
		return enabledFor(shopId);
	}

	public void evict(long shopId) {
		cache.remove(shopId);
	}

	TypeModules typeModules(long shopId) {
		return jdbc.queryForObject("""
				select t.default_modules, t.offered_modules from shop s join shop_type t on t.id = s.shop_type_id
				where s.id = ?""", (rs, i) -> new TypeModules(set(rs.getArray(1)), set(rs.getArray(2))), shopId);
	}

	private static Set<String> set(Array array) throws java.sql.SQLException {
		return array == null ? Set.of() : Set.of((String[]) array.getArray());
	}

	private static Long platformActor() {
		return CurrentActor.type() == ActorType.PLATFORM ? CurrentActor.id() : null;
	}
}
