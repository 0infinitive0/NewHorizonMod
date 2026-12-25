package newhorizon.expand.units.ammo;

import mindustry.entities.bullet.BulletType;
import mindustry.entities.units.WeaponMount;
import mindustry.gen.Unit;
import newhorizon.expand.units.maw.RampWeapon;

/**
 * A spinning-up gun that fires whatever its unit has loaded (see {@link AmmoSwitchAbility}). Its own {@link #bullet} is the standard kind, which
 * is what range and aiming go by, so every kind should reach as far.
 */
public class AmmoWeapon extends RampWeapon{
	public AmmoWeapon(String name){
		super(name);
	}

	@Override
	protected void shoot(Unit unit, WeaponMount mount, float shootX, float shootY, float rotation){
		AmmoSwitchAbility ammo = AmmoSwitchAbility.of(unit);
		if(ammo == null){
			super.shoot(unit, mount, shootX, shootY, rotation);
			return;
		}
		//The weapon is shared by every unit of the type, so the loaded round is in place only for this shot.
		BulletType standard = bullet;
		bullet = ammo.current().bullet;
		try{
			super.shoot(unit, mount, shootX, shootY, rotation);
		}finally{
			bullet = standard;
		}
	}
}
