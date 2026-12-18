package newhorizon.expand.units.maw;

import mindustry.entities.units.WeaponMount;
import mindustry.gen.Unit;
import mindustry.type.Weapon;

/**
 * A weapon that picks its own targets while a player flies the unit (as a point-defence weapon does), instead of waiting to be aimed and fired.
 * Under a Command AI or any other controller it behaves like an ordinary weapon.
 */
public class AutoWeapon extends Weapon{
	public AutoWeapon(String name){
		super(name);
		targetInterval = 8f;
		targetSwitchInterval = 14f;
	}

	@Override
	public void update(Unit unit, WeaponMount mount){
		boolean auto = unit.isPlayer();
		//The base class runs its own targeting only for a weapon that is not controllable and auto-targets.
		if(auto){
			controllable = false;
			autoTarget = true;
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
