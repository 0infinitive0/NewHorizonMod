package newhorizon.expand.units.maw;

import mindustry.ai.UnitStance;
import mindustry.ai.types.CommandAI;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.Unit;
import mindustry.type.Weapon;

/** A weapon that a unit under orders keeps quiet while a button (a stance) is on. A player flying the unit is not held back. */
public class StanceWeapon extends Weapon{
	/** While a commanded unit has this stance on, the weapon does not shoot. */
	public UnitStance holdStance;

	public StanceWeapon(String name){
		super(name);
	}

	@Override
	public void update(Unit unit, WeaponMount mount){
		if(holdStance != null && unit.controller() instanceof CommandAI ai && ai.hasStance(holdStance)){
			mount.shoot = false;
		}
		super.update(unit, mount);
	}
}
