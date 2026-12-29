package newhorizon.expand.units.wildlife;

import arc.Core;
import arc.Events;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.struct.IntMap;
import arc.struct.IntSeq;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.Vars;
import mindustry.content.Liquids;
import mindustry.game.EventType;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import mindustry.gen.Call;
import mindustry.gen.Groups;
import mindustry.gen.Posc;
import mindustry.gen.Unit;
import mindustry.type.ItemStack;
import mindustry.world.Tile;
import mindustry.world.blocks.storage.CoreBlock;
import newhorizon.NHSetting;
import newhorizon.content.WildlifeUnits;

import static mindustry.Vars.tilesize;

/**
 * The wild animals as a whole: they all live on one neutral team, spawn in herds now and then (never more than {@link #cap} alive), run when
 * they are shot at, and pay out loot to whoever kills them.
 */
public class Wildlife{
	/** Most animals alive at once in each habitat (land, water, air), all species of it together. */
	public static final int cap = 20;
	/** A sector needs at least this many open water tiles (water all around) before water animals spawn in it. */
	public static final int minWaterTiles = 40;
	/** The neutral team the animals belong to. */
	public static Team team = Team.derelict;
	/** The animals only spawn in campaign sectors. */
	public static boolean campaignOnly = true;
	/** With no recorded shooter, a kill is credited to the team with the closest unit or block within this distance. */
	public static float fallbackRange = 40f * tilesize;
	/** A herd's spot is at least this far from every building. The herd is scattered a few tiles around it. */
	public static float buildingGap = 12f * tilesize;
	/** Ticks until the next herd is tried (set again after every try). */
	public static float spawnTimer = 2400f;

	/** Animal id -> the team that last hurt it, who gets the loot if it dies. */
	private static final IntMap<Team> lastHit = new IntMap<>();
	private static boolean hooked;
	/** Open water tiles of the current world (x + y * width), found on first use after a world loads. */
	private static IntSeq waterTiles;

	public static void load(){
		if(hooked) return;
		hooked = true;
		Events.on(EventType.UnitDamageEvent.class, e -> {
			if(!Vars.net.client()) onDamage(e.unit, e.bullet);
		});
		Events.on(EventType.UnitDestroyEvent.class, e -> {
			if(!Vars.net.client()) onDeath(e.unit);
		});
		Events.on(EventType.WorldLoadEvent.class, e -> reset());
		Events.on(EventType.ResetEvent.class, e -> reset());
		Events.run(EventType.Trigger.update, Wildlife::update);
	}

	public static void reset(){
		lastHit.clear();
		waterTiles = null;
		spawnTimer = Mathf.random(1800f, 3600f);
	}

	public static boolean enabled(){
		return Core.settings.getBool(NHSetting.WILDLIFE, true);
	}

	public static boolean isWild(Unit unit){
		return unit != null && unit.type instanceof WildlifeType;
	}

	/** How many animals are alive, all habitats together. */
	public static int count(){
		int n = 0;
		for(Unit u : Groups.unit){
			if(isWild(u) && !u.dead()) n++;
		}
		return n;
	}

	/** How many animals of one habitat are alive. */
	public static int count(WildlifeType.Habitat habitat){
		int n = 0;
		for(Unit u : Groups.unit){
			if(isWild(u) && !u.dead() && ((WildlifeType)u.type).habitat == habitat) n++;
		}
		return n;
	}

	/** Whether the world is in a state where new animals may appear. */
	public static boolean allowed(){
		return !Vars.net.client() && enabled() && (!campaignOnly || Vars.state.isCampaign()) && Vars.state.isPlaying() && !Vars.state.gameOver;
	}

	// --- fright ---

	/** Frightens {@code victim} and every animal of the herd within 14 tiles, away from (fromX, fromY). */
	public static void alarm(Unit victim, float fromX, float fromY){
		float r = 14f * tilesize;
		Groups.unit.intersect(victim.x - r, victim.y - r, r * 2f, r * 2f, u -> {
			if(u.team != victim.team || !isWild(u) || !u.within(victim, r)) return;
			if(u.controller() instanceof WildlifeAI) ((WildlifeAI)u.controller()).startle(fromX, fromY);
		});
		if(victim.controller() instanceof WildlifeAI) ((WildlifeAI)victim.controller()).startle(fromX, fromY);
	}

	static void onDamage(Unit unit, Bullet bullet){
		if(!isWild(unit) || bullet == null) return;
		if(bullet.team != unit.team) lastHit.put(unit.id, bullet.team);
		//Away from whoever fired it, or from the bullet itself.
		float sx = bullet.x, sy = bullet.y;
		if(bullet.owner instanceof Posc){
			sx = ((Posc)bullet.owner).x();
			sy = ((Posc)bullet.owner).y();
		}
		alarm(unit, sx, sy);
	}

	// --- loot ---

	static void onDeath(Unit unit){
		if(!isWild(unit)) return;
		Team killer = lastHit.remove(unit.id);
		//Splash damage sends no event, so a splash kill has no recorded shooter: the team with the closest unit or block gets the loot.
		if(killer == null || killer == unit.team || killer == Team.derelict) killer = closestTeam(unit.x, unit.y, fallbackRange);
		if(killer == null) return;
		CoreBlock.CoreBuild core = Vars.state.teams.closestCore(unit.x, unit.y, killer);
		if(core == null) return;
		for(ItemStack s : ((WildlifeType)unit.type).rollLoot()){
			int accepted = core.acceptStack(s.item, s.amount, null);
			if(accepted > 0) Call.transferItemTo(null, s.item, accepted, unit.x, unit.y, core);
		}
	}

	/** The team (with a core) that has the closest unit or building within {@code range} of the point, ignoring the animals and the derelict team; null if none. */
	public static Team closestTeam(float x, float y, float range){
		Team[] best = {null};
		float[] bestD = {range * range};
		Groups.unit.intersect(x - range, y - range, range * 2f, range * 2f, u -> {
			if(u.dead() || isWild(u) || u.team == Team.derelict || u.team == team) return;
			float d = u.dst2(x, y);
			if(d < bestD[0] && Vars.state.teams.closestCore(x, y, u.team) != null){
				bestD[0] = d;
				best[0] = u.team;
			}
		});
		Vars.indexer.allBuildings(x, y, range, b -> {
			if(b.team == Team.derelict || b.team == team) return;
			float d = b.dst2(x, y);
			if(d < bestD[0] && Vars.state.teams.closestCore(x, y, b.team) != null){
				bestD[0] = d;
				best[0] = b.team;
			}
		});
		return best[0];
	}

	// --- spawning ---

	static void update(){
		if(!allowed()) return;
		spawnTimer -= Time.delta;
		if(spawnTimer > 0f) return;
		spawnTimer = spawnHerd() ? Mathf.random(2700f, 5400f) : 600f;
	}

	/** Spawns one herd in a random habitat that has room and a good spot. Returns whether it did. */
	public static boolean spawnHerd(){
		WildlifeType.Habitat[] hs = WildlifeType.Habitat.values();
		//A random order, so no habitat is always tried first.
		for(int i = hs.length - 1; i > 0; i--){
			int j = Mathf.random(i);
			WildlifeType.Habitat tmp = hs[i];
			hs[i] = hs[j];
			hs[j] = tmp;
		}
		for(WildlifeType.Habitat h : hs){
			if(spawnHerd(h)) return true;
		}
		return false;
	}

	/** Spawns one herd of a random species of the habitat at a good spot, if the habitat has room under the cap. Returns whether it did. */
	public static boolean spawnHerd(WildlifeType.Habitat habitat){
		int room = cap - count(habitat);
		if(room <= 0) return false;
		WildlifeType type = pickType(habitat);
		if(type == null) return false;
		Vec2 at = findSpawn(habitat);
		if(at == null) return false;
		int n = Math.min(room, Mathf.random(type.herdMin, type.herdMax));
		for(int i = 0; i < n; i++){
			float px = at.x + Mathf.range(3f * tilesize), py = at.y + Mathf.range(3f * tilesize);
			Tile t = Vars.world.tileWorld(px, py);
			boolean ok = t != null && (habitat == WildlifeType.Habitat.air || (habitat == WildlifeType.Habitat.water ? waterOpen(t.x, t.y, 0) : !t.solid() && !t.floor().isLiquid));
			if(!ok){
				px = at.x;
				py = at.y;
			}
			type.spawn(team, px, py);
		}
		return true;
	}

	public static WildlifeType pickType(WildlifeType.Habitat habitat){
		float total = 0f;
		for(WildlifeType t : WildlifeUnits.all){
			if(t.habitat == habitat) total += t.weight;
		}
		if(total <= 0f) return null;
		float roll = Mathf.random(total);
		WildlifeType last = null;
		for(WildlifeType t : WildlifeUnits.all){
			if(t.habitat != habitat) continue;
			last = t;
			roll -= t.weight;
			if(roll <= 0f) return t;
		}
		return last;
	}

	/** A spot for a herd of the habitat, away from every building ({@link #buildingGap}), from the enemy landing zone and from every unit that is not wild, or null after 40 tries. */
	public static Vec2 findSpawn(WildlifeType.Habitat habitat){
		int margin = 6;
		int w = Vars.world.width(), h = Vars.world.height();
		if(w <= margin * 2 || h <= margin * 2) return null;
		IntSeq water = habitat == WildlifeType.Habitat.water ? water() : null;
		if(habitat == WildlifeType.Habitat.water && water.size < minWaterTiles) return null;
		for(int i = 0; i < 40; i++){
			Tile t;
			if(water != null){
				int pos = water.get(Mathf.random(water.size - 1));
				t = Vars.world.tile(pos % w, pos / w);
			}else{
				t = Vars.world.tile(Mathf.random(margin, w - margin - 1), Mathf.random(margin, h - margin - 1));
			}
			if(t == null) continue;
			//Land: open dry ground. Water: the tile list is already open water. Air: anywhere.
			if(habitat == WildlifeType.Habitat.land && (t.solid() || t.legSolid() || t.build != null || t.floor().isLiquid || t.floor().isDeep())) continue;
			float wx = t.worldx(), wy = t.worldy();
			if(nearBuilding(wx, wy, buildingGap) || nearEnemySpawn(wx, wy) || nearStranger(wx, wy, 25f * tilesize)) continue;
			return new Vec2(wx, wy);
		}
		return null;
	}

	/** Open water of the world: water floors with water on every side within 2 tiles, so a swimmer never starts stranded. Cached until the next world load. */
	public static IntSeq water(){
		if(waterTiles != null) return waterTiles;
		IntSeq out = new IntSeq();
		int w = Vars.world.width(), h = Vars.world.height();
		for(int x = 2; x < w - 2; x++){
			for(int y = 2; y < h - 2; y++){
				if(waterOpen(x, y, 2)) out.add(x + y * w);
			}
		}
		return waterTiles = out;
	}

	/** Whether the tile and every tile within {@code reach} of it is free shallow or deep water. */
	static boolean waterOpen(int tx, int ty, int reach){
		for(int dx = -reach; dx <= reach; dx++){
			for(int dy = -reach; dy <= reach; dy++){
				Tile t = Vars.world.tile(tx + dx, ty + dy);
				if(t == null || t.solid() || t.build != null || !t.floor().isLiquid || t.floor().liquidDrop != Liquids.water) return false;
			}
		}
		return true;
	}

	private static boolean nearBuilding(float x, float y, float range){
		boolean[] hit = {false};
		Vars.indexer.allBuildings(x, y, range, b -> hit[0] = true);
		return hit[0];
	}

	private static boolean nearEnemySpawn(float x, float y){
		if(Vars.spawner == null) return false;
		Seq<Tile> spawns = Vars.spawner.getSpawns();
		float r = Vars.state.rules.dropZoneRadius + 10f * tilesize;
		for(Tile s : spawns){
			if(Mathf.within(x, y, s.worldx(), s.worldy(), r)) return true;
		}
		return false;
	}

	private static boolean nearStranger(float x, float y, float range){
		boolean[] hit = {false};
		Groups.unit.intersect(x - range, y - range, range * 2f, range * 2f, u -> {
			if(!isWild(u) && u.team != Team.derelict && Mathf.within(x, y, u.x, u.y, range)) hit[0] = true;
		});
		return hit[0];
	}
}
