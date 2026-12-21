package newhorizon.expand.units.torpedo;

import mindustry.ai.types.MissileAI;
import mindustry.entities.Units;
import mindustry.gen.Teamc;
import mindustry.gen.TimedKillc;
import mindustry.gen.WaterMovec;

/**
 * A torpedo's flight. It ignores where its launcher is aiming (a missile follows that) and homes on its own: on the nearest enemy ship it can
 * see, or if there is none on the nearest of anything else, once its homing delay is over; until then, and when it has nothing, it runs straight.
 */
public class TorpedoAI extends MissileAI{
	@Override
	public Teamc findMainTarget(float x, float y, float range, boolean air, boolean ground){
		Teamc ship = Units.closestEnemy(unit.team, x, y, range, u -> u instanceof WaterMovec && !u.dead && u.checkTarget(air, ground));
		return ship != null ? ship : super.findMainTarget(x, y, range, air, ground);
	}

	@Override
	public void updateMovement(){
		shooter = null;
		super.updateMovement();
		if(target != null && unit instanceof TimedKillc k && k.time() >= unit.type.homingDelay){
			unit.lookAt(target);
		}
	}
}
