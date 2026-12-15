package newhorizon.expand.units.modular;

import arc.math.Angles;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.Unit;
import mindustry.type.Weapon;

/**
 * The weapon of a laser sword: a continuous beam that is always on and has no cooldown. Nobody aims it: each weapon (each arm or claw) finds its own target,
 * the nearest enemy in reach of its beam (units and buildings, air and ground), turns to it and holds the beam on it. With nothing in reach it points
 * straight ahead of the unit, so the beam does not hang on the last thing it saw (or on the corner of the map).
 */
public class SwordWeapon extends Weapon{
	/** How far ahead of the unit the idle beam points. */
	public float idleAim = 100f;

	public SwordWeapon(String name){
		super(name);
		controllable = false;
		autoTarget = true;
		predictTarget = false;
		continuous = true;
		alwaysContinuous = true;
		alwaysShooting = true;
		targetInterval = 10f;
		targetSwitchInterval = 20f;
	}

	@Override
	public void update(Unit unit, WeaponMount mount){
		if(mount.target == null){
			mount.aimX = unit.x + Angles.trnsx(unit.rotation + baseRotation, idleAim);
			mount.aimY = unit.y + Angles.trnsy(unit.rotation + baseRotation, idleAim);
		}
		super.update(unit, mount);
	}
}
