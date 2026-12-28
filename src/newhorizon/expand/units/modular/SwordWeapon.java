package newhorizon.expand.units.modular;

import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Time;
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
	/** A pilot aims it: it points at their cursor instead of choosing its own target. Without a pilot it looks after itself as usual. */
	public boolean followsPilot;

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

	/**
	 * Turns toward the aim without ever going round behind: the game takes the shortest way, and when that way is past the end of the swing
	 * (the cursor having crossed from one side to the other) the weapon would stick there.
	 */
	private void turnToAim(Unit unit, WeaponMount mount){
		float axisX = unit.x + Angles.trnsx(unit.rotation - 90f, x, y), axisY = unit.y + Angles.trnsy(unit.rotation - 90f, x, y);
		mount.targetRotation = Angles.angle(axisX, axisY, mount.aimX, mount.aimY) - unit.rotation;
		if(rotationLimit >= 360f){
			mount.rotation = Angles.moveToward(mount.rotation, mount.targetRotation, rotateSpeed * Time.delta);
			return;
		}
		//Both as turns from the middle of the swing, -180 to 180, so that going from one to the other stays inside it.
		float half = rotationLimit / 2f;
		float want = Mathf.clamp(Mathf.mod(mount.targetRotation - baseRotation + 180f, 360f) - 180f, -half, half);
		float now = Mathf.mod(mount.rotation - baseRotation + 180f, 360f) - 180f;
		mount.rotation = baseRotation + Mathf.approachDelta(now, want, rotateSpeed);
	}

	@Override
	public void update(Unit unit, WeaponMount mount){
		if(followsPilot && unit.isPlayer()){
			mount.target = null;
			mount.aimX = unit.aimX();
			mount.aimY = unit.aimY();
			if(rotate && unit.canShoot()) turnToAim(unit, mount);
			//Turned already: the game's own turning is left out. It shoots all the same, always being on.
			mount.rotate = mount.shoot = false;
			//The weapon is shared by every unit of the type, so its own aiming is off only for this unit's turn.
			boolean auto = autoTarget;
			autoTarget = false;
			try{
				super.update(unit, mount);
			}finally{
				autoTarget = auto;
			}
			return;
		}
		if(mount.target == null){
			mount.aimX = unit.x + Angles.trnsx(unit.rotation + baseRotation, idleAim);
			mount.aimY = unit.y + Angles.trnsy(unit.rotation + baseRotation, idleAim);
		}
		super.update(unit, mount);
	}
}
