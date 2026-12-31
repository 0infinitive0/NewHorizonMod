package newhorizon.expand.units.maw;

import arc.math.Angles;
import arc.util.Time;
import mindustry.ai.UnitStance;
import mindustry.ai.types.CommandAI;
import mindustry.entities.Units;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.Unit;
import mindustry.gen.WaterMovec;
import mindustry.type.Weapon;

/**
 * A torpedo launcher. It looks for enemy ships (naval units, nothing else) in its range by itself, whoever controls the unit, turns to the
 * nearest and launches; the torpedoes then find their way to it over the water. It is never fired by hand, and a commanded unit with Hold Fire
 * on keeps it quiet.
 */
public class TorpedoWeapon extends Weapon{
	public TorpedoWeapon(String name){
		super(name);
		//Neither the pilot's trigger nor the AI's targeting touches it: it does its own.
		controllable = false;
		autoTarget = false;
	}

	@Override
	public void update(Unit unit, WeaponMount mount){
		float mx = unit.x + Angles.trnsx(unit.rotation - 90f, x, y), my = unit.y + Angles.trnsy(unit.rotation - 90f, x, y);
		float range = bullet.range;
		if((mount.retarget -= Time.delta) <= 0f){
			mount.target = Units.closestEnemy(unit.team, mx, my, range, u -> u instanceof WaterMovec && !u.dead && u.targetable(unit.team));
			mount.retarget = mount.target == null ? 20f : 45f;
		}
		//a target that died, went out of reach or went under
		if(mount.target != null && (mount.target instanceof Unit t && (t.dead || !t.targetable(unit.team)) || !mount.target.within(mx, my, range + (mount.target instanceof Unit t2 ? t2.hitSize / 2f : 0f)))){
			mount.target = null;
		}
		boolean held = unit.controller() instanceof CommandAI ai && ai.hasStance(UnitStance.holdFire);
		boolean shoot = mount.target != null && !held;
		if(mount.target != null){
			mount.aimX = mount.target.getX();
			mount.aimY = mount.target.getY();
		}
		mount.shoot = shoot;
		mount.rotate = shoot;
		super.update(unit, mount);
	}
}
