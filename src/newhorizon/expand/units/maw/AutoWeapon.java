package newhorizon.expand.units.maw;

import mindustry.entities.units.WeaponMount;
import mindustry.gen.Unit;
import mindustry.type.Weapon;

/**
 * A weapon that picks its own targets while a player flies the unit (as a point-defence weapon does), instead of waiting to be aimed and fired.
 * Under a Command AI or any other controller it behaves like an ordinary weapon.
 */
public class AutoWeapon extends Weapon{
	/** Whether it picks its own targets while a player flies the unit; off, the player aims and fires it. */
	public boolean autoWhenPiloted = true;

	public AutoWeapon(String name){
		super(name);
		targetInterval = 8f;
		targetSwitchInterval = 14f;
	}

	@Override
	public void update(Unit unit, WeaponMount mount){
		boolean auto = autoWhenPiloted && unit.isPlayer();
		//The base class runs its own targeting only for a weapon that is not controllable and auto-targets.
		if(auto){
			controllable = false;
			autoTarget = true;
			//The unit has just copied the pilot's trigger (not held) onto the mount, and the base class works out the warm-up from it before it
			//targets: put back what the weapon decided last frame, or a weapon that ramps up would never leave zero.
			mount.shoot = mount.target != null;
		}
		try{
			super.update(unit, mount);
		}finally{
			if(auto){
				controllable = true;
				autoTarget = false;
			}
		}
	}
}
