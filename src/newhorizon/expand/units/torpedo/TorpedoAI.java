package newhorizon.expand.units.torpedo;

import mindustry.ai.types.MissileAI;
import mindustry.gen.TimedKillc;

/**
 * A missile's flight, with homing of its own. A missile turns to where the unit that launched it is aiming; a torpedo with no launcher alive
 * (or none at all) turns to the nearest target it can see, once its homing delay is over, and otherwise runs straight.
 */
public class TorpedoAI extends MissileAI{
	@Override
	public void updateMovement(){
		super.updateMovement();
		if(shooter != null && !shooter.dead) return;
		if(target != null && unit instanceof TimedKillc k && k.time() >= unit.type.homingDelay){
			unit.lookAt(target);
		}
	}
}
