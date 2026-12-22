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

	/** Which way it last went round land (1 left, -1 right), so that it does not flip between the two. */
	protected int side = 1;
	protected float lastX, lastY;
	protected int stuckTicks, sample;

	@Override
	public Teamc findMainTarget(float x, float y, float range, boolean air, boolean ground){
		Teamc ship = Units.closestEnemy(unit.team, x, y, range, u -> u instanceof WaterMovec && !u.dead && u.checkTarget(air, ground));
		return ship != null ? ship : super.findMainTarget(x, y, range, air, ground);
	}

	@Override
	public void updateMovement(){
		shooter = null;
		super.updateMovement();
		boolean homing = target != null && unit instanceof TimedKillc k && k.time() >= unit.type.homingDelay;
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

	/** Whether the water ahead on this heading is clear for the next few steps. */
	protected boolean clear(float angle){
		for(float d : probes){
			int tx = Mathf.round((unit.x + Angles.trnsx(angle, d)) / 8f), ty = Mathf.round((unit.y + Angles.trnsy(angle, d)) / 8f);
			if(EntityCollisions.waterSolid(tx, ty)) return false;
		}
		return true;
	}

	/** The heading nearest the wanted one that has clear water ahead. */
	protected float clearHeading(float wanted){
		if(clear(wanted)) return wanted;
		for(int i = 1; i <= turnSteps; i++){
			for(int s = 0; s < 2; s++){
				int dir = s == 0 ? side : -side;
				float a = wanted + dir * i * turnStep;
				if(clear(a)){
					side = dir;
					return a;
				}
			}
		}
		return wanted;
	}
}
