package newhorizon.expand.units.spore;

import arc.math.Mathf;
import arc.math.geom.Position;
import arc.struct.Seq;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.game.Team;
import mindustry.gen.Unit;
import mindustry.world.Tile;

import static mindustry.Vars.tilesize;

/**
 * The enemy's spawn zone: the drop zone round each ground spawn of the wave team, which kills whatever of ours is in it when a wave lands. Units
 * that keep out of it stay a little clear of its rim and slide round it instead of through it.
 */
public class SpawnZone{
	/** How far outside the drop zone's rim they stay. */
	public static final float margin = 3f * tilesize;

	/** The closest spawn whose zone (with the margin and {@code extra}) holds the point, for a unit of {@code team}, or null. */
	public static Tile zoneAt(Team team, float x, float y, float extra){
		if(Vars.spawner == null || Vars.state == null || !Vars.state.rules.waves || team == Vars.state.rules.waveTeam) return null;
		Seq<Tile> spawns = Vars.spawner.getSpawns();
		float r = Vars.state.rules.dropZoneRadius + margin + extra;
		Tile best = null;
		float bestDst = Float.MAX_VALUE;
		for(int i = 0; i < spawns.size; i++){
			Tile s = spawns.get(i);
			float d = Mathf.dst2(x, y, s.worldx(), s.worldy());
			if(d < r * r && d < bestDst){
				best = s;
				bestDst = d;
			}
		}
		return best;
	}

	/** True if the point is in an enemy spawn zone (or its margin) as far as a unit of {@code team} is concerned. */
	public static boolean inside(Team team, Position p){
		return zoneAt(team, p.getX(), p.getY(), 0f) != null;
	}

	/**
	 * Keeps an AI-driven unit out: whatever pushes it towards the zone, the part of its velocity that points at the spawn is cancelled, so it slides along
	 * the rim; a unit that is already inside (spawned there, knocked in) is pushed out. Run every tick.
	 */
	public static void keepOut(Unit unit){
		if(unit.isPlayer() || unit.dead) return;
		Tile s = zoneAt(unit.team, unit.x, unit.y, 0f);
		if(s == null) return;

		float rim = Vars.state.rules.dropZoneRadius + margin;
		Tmp.v1.set(unit.x - s.worldx(), unit.y - s.worldy());
		float dst = Tmp.v1.len();
		//Dead centre of a spawn: any way out will do.
		if(dst < 0.01f) Tmp.v1.set(1f, 0f); else Tmp.v1.scl(1f / dst);

		//No more heading in. What is left runs along the rim; with nothing left (straight at the spawn) it is nudged sideways to get round.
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
	}
}
