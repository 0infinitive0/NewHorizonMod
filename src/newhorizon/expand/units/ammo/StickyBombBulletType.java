package newhorizon.expand.units.ammo;

import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.Building;
import mindustry.gen.Bullet;
import mindustry.gen.Hitboxc;
import mindustry.gen.Unit;

/**
 * A round that leaves a {@link DelayedChargeBulletType} where it lands: stuck on the unit it hits, on the building it strikes, or lying where
 * it ran out. The round's own damage is dealt on impact; the blast is the charge's. No weapon uses it at present: give one this as its bullet,
 * with the charge's delay, splash damage and hit effect set.
 */
public class StickyBombBulletType extends BasicBulletType{
	public DelayedChargeBulletType charge;

	public StickyBombBulletType(float speed, float damage, DelayedChargeBulletType charge){
		super(speed, damage);
		this.charge = charge;
	}

	@Override
	public void hitEntity(Bullet bullet, Hitboxc entity, float health){
		super.hitEntity(bullet, entity, health);
		charge.plant(bullet, bullet.x, bullet.y, entity instanceof Unit unit ? unit : null);
	}

	@Override
	public void hitTile(Bullet bullet, Building build, float x, float y, float initialHealth, boolean direct){
		super.hitTile(bullet, build, x, y, initialHealth, direct);
		if(direct) charge.plant(bullet, x, y, null);
	}

	@Override
	public void despawned(Bullet bullet){
		super.despawned(bullet);
		charge.plant(bullet, bullet.x, bullet.y, null);
	}
}
