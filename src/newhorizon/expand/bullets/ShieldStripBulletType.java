package newhorizon.expand.bullets;

import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.Bullet;
import mindustry.gen.Hitboxc;
import mindustry.gen.Unit;

/**
 * A bullet that strips the shield of the unit it hits (see {@link ShieldStrip}) and keeps it from coming back for {@link #lockTicks}.
 * It cannot be absorbed by a force field or reflected by a shield arc, so it reaches the unit behind the shield.
 */
public class ShieldStripBulletType extends BasicBulletType{
	/** Ticks the shield is kept from regenerating after a hit. */
	public float lockTicks = 60f * 8f;

	public ShieldStripBulletType(float speed, float damage){
		super(speed, damage);
		absorbable = false;
		reflectable = false;
	}

	@Override
	public void hitEntity(Bullet b, Hitboxc entity, float health){
		super.hitEntity(b, entity, health);
		if(entity instanceof Unit) ShieldStrip.strip((Unit)entity, lockTicks);
	}
}
