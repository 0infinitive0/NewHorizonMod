package newhorizon.expand.units.spore;

import arc.math.Mathf;
import arc.math.geom.Position;
import arc.struct.Seq;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.ai.types.CommandAI;
import mindustry.entities.units.AIController;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.gen.Unit;
import mindustry.world.Tile;
import mindustry.world.blocks.defense.turrets.Turret;
import mindustry.world.meta.BlockFlag;
import newhorizon.expand.units.ai.SporelingAI;

import static mindustry.Vars.tilesize;

/**
 * Places a flying unit keeps out of, as discs on the map: the enemy's spawn zones (the drop zone round each ground spawn of the wave team, which
 * kills whatever of ours is in it when a wave lands) and the reach of the enemy's turrets that can shoot into the air and have something to shoot
 * with (not while the unit has an enemy unit in reach to hunt). Units that keep out stay a little clear of the rim and slide round it instead of through it.
 */
public class DangerZones{
	/** How far outside a rim they stay. */
	public static final float margin = 3f * tilesize;
	/** Ticks the list of dangerous turrets is kept before it is looked up again (it is the same for every unit of a team). */
	private static final float refresh = 10f;

	private static final Seq<Building> turrets = new Seq<>();
	private static float turretsAt = -1000f;
	private static Team turretsFor;

	public interface ZoneCons{
		/** A disc with its centre and the radius, margin included, that the unit stays outside of. */
		void get(float x, float y, float rim);
	}

	/**
	 * Runs {@code cons} for every disc that holds the point (the rim grown by {@code extra}) for a unit of {@code team}. The turrets' reach is only
	 * included with {@code turrets}: a unit with an enemy unit to go for takes that risk.
	 */
	public static void each(Team team, float x, float y, float extra, boolean turrets, ZoneCons cons){
		if(Vars.state == null || Vars.indexer == null) return;

		//Spawn zones: only when there are waves, and not the wave team's own.
		if(Vars.spawner != null && Vars.state.rules.waves && team != Vars.state.rules.waveTeam){
			float rim = Vars.state.rules.dropZoneRadius + margin;
			Seq<Tile> spawns = Vars.spawner.getSpawns();
			for(int i = 0; i < spawns.size; i++){
				Tile s = spawns.get(i);
				if(Mathf.within(x, y, s.worldx(), s.worldy(), rim + extra)) cons.get(s.worldx(), s.worldy(), rim);
			}
		}

		//Turrets that hit air and are loaded.
		if(!turrets) return;
		refreshTurrets(team);
		for(int i = 0; i < DangerZones.turrets.size; i++){
			Building b = DangerZones.turrets.get(i);
			if(!b.isValid()) continue;
			float rim = ((Turret.TurretBuild)b).range() + margin;
			if(Mathf.within(x, y, b.x, b.y, rim + extra)) cons.get(b.x, b.y, rim);
		}
	}

	private static void refreshTurrets(Team team){
		if(turretsFor == team && Time.time - turretsAt < refresh && Time.time >= turretsAt) return;
		turretsFor = team;
		turretsAt = Time.time;
		turrets.clear();
		for(Building b : Vars.indexer.getEnemy(team, BlockFlag.turret)){
			if(b instanceof Turret.TurretBuild t && ((Turret)t.block).targetAir && t.hasAmmo()) turrets.add(b);
		}
	}

	/** True if the point is in an enemy spawn zone, which a unit of {@code team} never goes into, whatever it is after. */
	public static boolean inSpawnZone(Team team, Position p){
		boolean[] in = {false};
		each(team, p.getX(), p.getY(), 0f, false, (x, y, r) -> in[0] = true);
		return in[0];
	}

	private static java.lang.reflect.Field innerAI;

	/** True if the unit's brain is a hunter (the Mote's, which a Command AI hands the unit to under the Hunt command) and has an enemy unit to go for. */
	public static boolean hasPrey(Unit unit){
		Object c = unit.controller();
		if(c instanceof CommandAI){
			try{
				if(innerAI == null){
					innerAI = CommandAI.class.getDeclaredField("commandController");
					innerAI.setAccessible(true);
				}
				c = (AIController)innerAI.get(c);
			}catch(Exception e){
				return false;
			}
		}
		return c instanceof SporelingAI ai && ai.hasPrey();
	}

	/**
	 * Keeps an AI-driven unit out: whatever pushes it towards a disc, the part of its velocity that points at the centre is cancelled, so it slides along
	 * the rim; a unit that is already inside (spawned there, a turret built on top of it) is pushed out. Run every tick.
	 */
	public static void keepOut(Unit unit){
		if(unit.isPlayer() || unit.dead) return;
		//With an enemy unit to hunt, the turrets' reach is no reason to turn back (the spawn zones still are).
		boolean hunting = hasPrey(unit);
		each(unit.team, unit.x, unit.y, 0f, !hunting, (cx, cy, rim) -> {
			Tmp.v1.set(unit.x - cx, unit.y - cy);
			float dst = Tmp.v1.len();
			//Dead centre: any way out will do.
			if(dst < 0.01f) Tmp.v1.set(1f, 0f); else Tmp.v1.scl(1f / dst);

			//No more heading in. What is left runs along the rim; with nothing left (straight at the centre) it is nudged sideways to get round.
			float in = unit.vel.dot(Tmp.v1);
			if(in < 0f){
				unit.vel.mulAdd(Tmp.v1, -in);
				if(unit.vel.len() < unit.speed() * 0.3f){
					Tmp.v2.set(-Tmp.v1.y, Tmp.v1.x).scl(unit.speed() * 0.3f);
					unit.vel.add(Tmp.v2);
				}
			}
			//Inside the rim itself: out, the faster the deeper.
			if(dst < rim - 4f){
				unit.vel.mulAdd(Tmp.v1, unit.speed() * 0.25f * Mathf.clamp((rim - dst) / rim + 0.3f));
			}
		});
	}
}
