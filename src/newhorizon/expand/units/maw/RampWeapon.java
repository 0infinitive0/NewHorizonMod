package newhorizon.expand.units.maw;

import arc.util.Time;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.Unit;
import mindustry.type.Weapon;

/** A weapon that starts slow and spins up while it keeps firing; the warm-up drains again when it stops. */
public class RampWeapon extends Weapon{
	/** Fire-rate multiplier once fully warmed up (1 = no ramp). */
	public float rampSpeed = 2.5f;

	public RampWeapon(String name){
		super(name);
		shootWarmupSpeed = 0.02f;
	}

	@Override
	public void update(Unit unit, WeaponMount mount){
		super.update(unit, mount);
		//The base class drains the reload by 1 per tick; this adds the extra the warm-up has earned.
		if(mount.warmup > 0.0001f && mount.reload > 0f){
			mount.reload = Math.max(0f, mount.reload - Time.delta * unit.reloadMultiplier * mount.warmup * (rampSpeed - 1f));
		}
	}
}
