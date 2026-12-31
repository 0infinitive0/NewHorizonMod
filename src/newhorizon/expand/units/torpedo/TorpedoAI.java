package newhorizon.expand.units.torpedo;

import arc.math.Angles;
import arc.math.Mathf;
import mindustry.ai.types.MissileAI;
import mindustry.entities.EntityCollisions;
import mindustry.entities.Units;
import mindustry.gen.Teamc;
import mindustry.gen.TimedKillc;
import mindustry.gen.WaterMovec;

/**
 * A torpedo's flight. It ignores where its launcher is aiming (a missile follows that) and homes on its own: on the nearest enemy ship it can
 * see, or if there is none on the nearest of anything else, once its homing delay is over; until then, and when it has nothing, it runs straight.
 *
 * <p>It also keeps off the shore: it looks along its heading and, when land is in the way, turns to the nearest heading that is clear, and a
 * torpedo that has stopped moving (wedged on a point of land) goes off at once instead of sitting there until its fuel runs out.
 */
public class TorpedoAI extends MissileAI{
	/** How far ahead it looks for land, in several steps. */
	public float[] probes = {28f, 60f, 96f};
	/** The steps of turning it tries to get round land, in degrees. */
	public float turnStep = 22f;
	public int turnSteps = 7;

	/** How much faster it is (times) while it has an open line to its target, and how quickly it gets there, per tick. */
	public float fastMult = 2f, fastRate = 0.04f;

	/** The speed multiplier it is at now: 1 at launch and while land is in the way, up to {@link #fastMult} with a clear line to the target. */
	protected float boost = 1f;

	/** Which way it last went round land (1 left, -1 right), so that it does not flip between the two. */
	protected int side = 1;
	/** How long, in ticks of open water, it goes on favouring that side, and what is left of it. */
	public int commitTicks = 90;
	protected int avoiding;
	protected float lastX, lastY;
	protected int stuckTicks, sample;

	/** Goes for ships and nothing else: with none to see it runs straight on. */
	public boolean shipsOnly = false;

	@Override
	public Teamc findMainTarget(float x, float y, float range, boolean air, boolean ground){
		Teamc ship = Units.closestEnemy(unit.team, x, y, range, u -> u instanceof WaterMovec && !u.dead && u.checkTarget(air, ground));
		return ship != null || shipsOnly ? ship : super.findMainTarget(x, y, range, air, ground);
	}

	@Override
	public void updateMovement(){
		shooter = null;
		boolean homing = target != null && unit instanceof TimedKillc k && k.time() >= unit.type.homingDelay;
		//It starts slow and picks up speed once it can see its target (no land between).
		boost = Mathf.approachDelta(boost, homing && lineClear(target) ? fastMult : 1f, fastRate);
		unit.speedMultiplier *= boost;
		super.updateMovement();
		float wanted = homing ? unit.angleTo(target) : unit.rotation;
		float heading = clearHeading(wanted);
		if(homing || heading != wanted) unit.lookAt(heading);

		//A torpedo that cannot move, on a point of land, goes off now (it is checked every eighth tick, once it is up to speed).
		if(unit instanceof TimedKillc k && k.time() > unit.type.missileAccelTime + 20f && (sample = (sample + 1) % 8) == 0){
			if(unit.dst(lastX, lastY) < unit.type.speed * 8f * 0.25f) stuckTicks += 8;
			else stuckTicks = 0;
			lastX = unit.x; lastY = unit.y;
			if(stuckTicks >= 40) unit.kill();
		}
	}

	/** Whether the line from the torpedo to the target crosses only water. */
	protected boolean lineClear(Teamc t){
		float dx = t.getX() - unit.x, dy = t.getY() - unit.y, len = Mathf.len(dx, dy);
		for(float d = 8f; d < len; d += 8f){
			float f = d / len;
			if(EntityCollisions.waterSolid(Mathf.round((unit.x + dx * f) / 8f), Mathf.round((unit.y + dy * f) / 8f))) return false;
		}
		return true;
	}

	/** Whether the water ahead on this heading is clear for the next few steps. */
	protected boolean clear(float angle){
		for(float d : probes){
			int tx = Mathf.round((unit.x + Angles.trnsx(angle, d)) / 8f), ty = Mathf.round((unit.y + Angles.trnsy(angle, d)) / 8f);
			if(EntityCollisions.waterSolid(tx, ty)) return false;
		}
		return true;
	}

	/**
	 * The heading nearest the wanted one that has clear water ahead. While it is getting round something it keeps to the side it started round (so
	 * that it follows the shore to its end instead of flipping back and forth), unless that side has no clear heading left.
	 */
	protected float clearHeading(float wanted){
		if(clear(wanted)){
			if(avoiding > 0) avoiding--;
			return wanted;
		}
		boolean committed = avoiding > 0;
		avoiding = commitTicks;
		for(int i = 1; i <= turnSteps * 2; i++){
			//committed: all the steps of its own side first, then the other's. Not yet: the smallest turn either way.
			int step = committed ? (i - 1) % turnSteps + 1 : (i + 1) / 2;
			int dir = committed ? (i <= turnSteps ? side : -side) : (i % 2 == 1 ? side : -side);
			float a = wanted + dir * step * turnStep;
			if(clear(a)){
				side = dir;
				return a;
			}
		}
		return wanted;
	}
}
