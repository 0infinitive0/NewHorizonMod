package newhorizon.expand.units.wildlife;

import arc.Core;
import arc.Events;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.struct.IntMap;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.Vars;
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
	/** Most animals alive at once, all species together. */
	public static final int cap = 20;
	/** The neutral team the animals belong to. */
	public static Team team = Team.derelict;
	/** The animals only spawn in campaign sectors. */
	public static boolean campaignOnly = true;
	/** Ticks until the next herd is tried (set again after every try). */
	public static float spawnTimer = 2400f;

	/** Animal id -> the team that last hurt it, who gets the loot if it dies. */
	private static final IntMap<Team> lastHit = new IntMap<>();
	private static boolean hooked;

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
		spawnTimer = Mathf.random(1800f, 3600f);
	}

	public static boolean enabled(){
		return Core.settings.getBool(NHSetting.WILDLIFE, true);
	}

	public static boolean isWild(Unit unit){
		return unit != null && unit.type instanceof WildlifeType;
	}

	/** How many animals are alive. */
	public static int count(){
		int n = 0;
		for(Unit u : Groups.unit){
			if(isWild(u) && !u.dead()) n++;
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
		if(killer == null || killer == unit.team || killer == Team.derelict) return;
		CoreBlock.CoreBuild core = Vars.state.teams.closestCore(unit.x, unit.y, killer);
		if(core == null) return;
		for(ItemStack s : ((WildlifeType)unit.type).rollLoot()){
			int accepted = core.acceptStack(s.item, s.amount, null);
			if(accepted > 0) Call.transferItemTo(null, s.item, accepted, unit.x, unit.y, core);
		}
	}

	// --- spawning ---

	static void update(){
		if(!allowed()) return;
		spawnTimer -= Time.delta;
		if(spawnTimer > 0f) return;
		spawnTimer = spawnHerd() ? Mathf.random(2700f, 5400f) : 600f;
	}

	/** Spawns one herd of a random species at a random spot, if there is room under the cap and a good spot. Returns whether it did. */
	public static boolean spawnHerd(){
		int room = cap - count();
		if(room <= 0) return false;
		WildlifeType type = pickType();
		if(type == null) return false;
		Vec2 at = findSpawn();
		if(at == null) return false;
		int n = Math.min(room, Mathf.random(type.herdMin, type.herdMax));
		for(int i = 0; i < n; i++){
			float px = at.x + Mathf.range(3f * tilesize), py = at.y + Mathf.range(3f * tilesize);
			Tile t = Vars.world.tileWorld(px, py);
			if(t == null || t.solid() || t.floor().isDeep()){
				px = at.x;
				py = at.y;
			}
			type.spawn(team, px, py);
		}
		return true;
	}

	public static WildlifeType pickType(){
		float total = 0f;
		for(WildlifeType t : WildlifeUnits.all) total += t.weight;
		if(total <= 0f) return null;
		float roll = Mathf.random(total);
		for(WildlifeType t : WildlifeUnits.all){
			roll -= t.weight;
			if(roll <= 0f) return t;
		}
		return WildlifeUnits.all.peek();
	}

	/** Open ground away from every building (24 tiles, so a herd scattered around the spot is still 20 clear), from the enemy landing zone and from every unit that is not wild, or null after 40 tries. */
	public static Vec2 findSpawn(){
		int margin = 6;
		int w = Vars.world.width(), h = Vars.world.height();
		if(w <= margin * 2 || h <= margin * 2) return null;
		for(int i = 0; i < 40; i++){
			int tx = Mathf.random(margin, w - margin - 1), ty = Mathf.random(margin, h - margin - 1);
			Tile t = Vars.world.tile(tx, ty);
			if(t == null || t.solid() || t.legSolid() || t.build != null || t.floor().isLiquid || t.floor().isDeep()) continue;
			float wx = t.worldx(), wy = t.worldy();
			if(nearBuilding(wx, wy, 24f * tilesize) || nearEnemySpawn(wx, wy) || nearStranger(wx, wy, 25f * tilesize)) continue;
			return new Vec2(wx, wy);
		}
		return null;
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
