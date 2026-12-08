package newhorizon.expand.units.wildlife;

import arc.math.Angles;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.util.Time;
import mindustry.Vars;
import mindustry.entities.units.AIController;
import mindustry.gen.Groups;
import mindustry.gen.Unit;
import mindustry.world.Tile;
import newhorizon.content.WildlifeUnits;

import static mindustry.Vars.tilesize;

/**
 * Grazing and running, nothing else. An animal wanders to a nearby point, now and then stands still, and drifts back towards the rest of its
 * herd when it strays. When it is hurt, or a bullet of another team passes close, it runs straight away from the source at high speed for
 * {@link #fleeTime} ticks (the {@code startled} status), then calms down. It never targets anything.
 */
public class WildlifeAI extends AIController{
	/** How long a fright lasts, in ticks. */
	public float fleeTime = 360f;
	/** A bullet of another team closer than this frightens it. */
	public float nearMiss = 5f * tilesize;
	/** Same-species animals within this distance count as the herd. */
	public float herdRadius = 12f * tilesize;
	/** Farther than this from the herd's centre, a wander goal is pulled towards it. */
	public float herdSlack = 5f * tilesize;

	private final Vec2 goal = new Vec2(), herd = new Vec2(), tmp = new Vec2();
	private boolean hasGoal, herdFound;
	private float wait, goalTimer, herdTimer, scanTimer, fleeTimer, fleeAngle, lastHealth = -1f;

	private boolean air(){
		return unit.type instanceof WildlifeType && ((WildlifeType)unit.type).habitat == WildlifeType.Habitat.air;
	}

	/** Flyers cover ground fast, so their herd is spread over a much larger area. */
	private float reach(){
		return air() ? 2.5f : 1f;
	}

	public boolean fleeing(){
		return fleeTimer > 0f;
	}

	public float fleeAngle(){
		return fleeAngle;
	}

	/** Runs away from the point (fromX, fromY). */
	public void startle(float fromX, float fromY){
		if(unit == null) return;
		float d = Mathf.dst(fromX, fromY, unit.x, unit.y);
		fleeAngle = d < 0.01f ? Mathf.random(360f) : Angles.angle(fromX, fromY, unit.x, unit.y);
		fleeTimer = fleeTime;
		hasGoal = false;
		wait = 0f;
		unit.apply(WildlifeUnits.startled, fleeTime + 30f);
	}

	/** Nothing to aim at, ever. */
	@Override
	public void updateTargeting(){
	}

	@Override
	public void updateMovement(){
		if(lastHealth < 0f) lastHealth = unit.health;
		//Hurt by something that sent no event (splash, fire): run from the closest stranger, or anywhere.
		if(unit.health < lastHealth - 0.01f && fleeTimer <= 0f){
			Unit near = closestStranger(20f * tilesize);
			if(near != null) startle(near.x, near.y);
			else startle(unit.x + Mathf.range(8f), unit.y + Mathf.range(8f));
		}
		lastHealth = unit.health;

		scanTimer -= Time.delta;
		if(scanTimer <= 0f){
			scanTimer = 6f;
			scanBullets();
		}

		if(fleeTimer > 0f){
			fleeTimer -= Time.delta;
			run(steer(fleeAngle), 1f);
			return;
		}
		graze();
	}

	private void scanBullets(){
		float r = nearMiss;
		var found = new float[2];
		boolean[] any = {false};
		Groups.bullet.intersect(unit.x - r, unit.y - r, r * 2f, r * 2f, b -> {
			if(any[0] || b.team == unit.team || b.type == null) return;
			if(!b.within(unit, r)) return;
			any[0] = true;
			found[0] = b.x;
			found[1] = b.y;
		});
		if(any[0]) Wildlife.alarm(unit, found[0], found[1]);
	}

	private Unit closestStranger(float range){
		Unit[] best = {null};
		Groups.unit.intersect(unit.x - range, unit.y - range, range * 2f, range * 2f, u -> {
			if(u == unit || u.team == unit.team || !u.within(unit, range)) return;
			if(best[0] == null || u.dst2(unit) < best[0].dst2(unit)) best[0] = u;
		});
		return best[0];
	}

	private void graze(){
		herdTimer -= Time.delta;
		if(herdTimer <= 0f){
			herdTimer = 30f;
			findHerd();
		}

		if(wait > 0f){
			wait -= Time.delta;
			return;
		}
		goalTimer -= Time.delta;
		if(!hasGoal || goalTimer <= 0f || unit.within(goal, 6f)){
			pickGoal();
			if(!hasGoal) return;
		}
		tmp.set(goal).sub(unit);
		run(steer(tmp.angle()), 0.5f);
	}

	private void pickGoal(){
		boolean air = unit.type instanceof WildlifeType && ((WildlifeType)unit.type).habitat == WildlifeType.Habitat.air;
		//Standing still about two times in five (a flyer hovers about one time in ten).
		if(Mathf.chance(air ? 0.1 : 0.4)){
			hasGoal = false;
			wait = Mathf.random(60f, 240f);
			return;
		}
		goal.trns(Mathf.random(360f), (air ? Mathf.random(4f, 10f) : Mathf.random(3f, 8f)) * tilesize).add(unit);
		if(herdFound && herd.dst(unit) > herdSlack * reach()) goal.lerp(herd, 0.6f);
		hasGoal = true;
		goalTimer = 480f;
	}

	private void findHerd(){
		herdFound = false;
		float[] sum = new float[3];
		float r = herdRadius * reach();
		Groups.unit.intersect(unit.x - r, unit.y - r, r * 2f, r * 2f, u -> {
			if(u == unit || u.type != unit.type || u.team != unit.team || !u.within(unit, r)) return;
			sum[0] += u.x;
			sum[1] += u.y;
			sum[2]++;
		});
		if(sum[2] > 0){
			herd.set(sum[0] / sum[2], sum[1] / sum[2]);
			herdFound = true;
		}
	}

	private void run(float angle, float share){
		unit.movePref(tmp.trns(angle, unit.speed() * share));
		unit.lookAt(angle);
	}

	/** The first heading near {@code angle} that is open ground, tried in a fixed order; with none, it backs off. */
	public float steer(float angle){
		float[] offsets = {0f, 35f, -35f, 70f, -70f, 110f, -110f};
		float side = unit.id % 2 == 0 ? 1f : -1f;
		for(float o : offsets){
			float a = angle + o * side;
			if(open(a)) return a;
		}
		return angle + 180f;
	}

	/** Distance from a world point to the closest map edge. */
	private static float edge(float x, float y, int w, int h){
		return Math.min(Math.min(x, y), Math.min(w * tilesize - x, h * tilesize - y));
	}

	private boolean open(float angle){
		WildlifeType.Habitat habitat = unit.type instanceof WildlifeType ? ((WildlifeType)unit.type).habitat : WildlifeType.Habitat.land;
		//Probes every 4 units (finer than a tile), so a one-tile strip of water or a wall corner is never stepped over. A flyer is fast and
		//coasts, so it looks further ahead.
		float max = habitat == WildlifeType.Habitat.air ? Math.max(unit.hitSize * 1.8f, 6f * tilesize) : Math.max(unit.hitSize, 8f) * 1.8f;
		int w = Vars.world.width(), h = Vars.world.height();
		for(float d = 4f; d < max + 4f; d += 4f){
			float dd = Math.min(d, max);
			float px = unit.x + Mathf.cosDeg(angle) * dd, py = unit.y + Mathf.sinDeg(angle) * dd;
			Tile t = Vars.world.tileWorld(px, py);
			//Everyone keeps off the map edge; a flyer is stopped by nothing else.
			if(t == null) return false;
			if(habitat == WildlifeType.Habitat.air){
				//Within 3 tiles of the edge, heading further towards it is refused; heading away from it is always fine.
				float margin = 3f * tilesize;
				if(edge(px, py, w, h) < margin && edge(px, py, w, h) < edge(unit.x, unit.y, w, h)) return false;
				continue;
			}
			if(!unit.canPass(t.x, t.y) || t.build != null) return false;
			if(habitat == WildlifeType.Habitat.land && t.floor().isDeep()) return false;
			if(habitat == WildlifeType.Habitat.water && !t.floor().isLiquid) return false;
		}
		return true;
	}
}
