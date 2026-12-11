package newhorizon.expand.units.ai;

import mindustry.entities.Units;
import mindustry.entities.units.AIController;
import mindustry.gen.Teamc;

/**
 * For a unit with no weapon, whose damage is an ability that works around it (the Aegis Orb): it goes for the nearest enemy, unit or building, and
 * stays within {@link #hold} of it, or heads for the enemy core while it sees none.
 */
public class OrbAI extends AIController{
	/** How far it looks for something to go for, and how close it holds to it. */
	public float seek = 700f, hold = 36f;

	@Override
	public Teamc findMainTarget(float x, float y, float range, boolean air, boolean ground){
		return Units.closestTarget(unit.team, x, y, seek, u -> !u.dead(), t -> true);
	}

	@Override
	public void updateTargeting(){
		//The base class only looks for a target for a unit that has weapons.
		if(retarget()) target = findMainTarget(unit.x, unit.y, seek, true, true);
		if(invalid(target)) target = null;
	}

	@Override
	public void updateMovement(){
		if(target != null){
			moveTo(target, hold);
		}else{
			Teamc core = unit.closestEnemyCore();
			if(core != null) moveTo(core, 120f);
		}
	}
}
