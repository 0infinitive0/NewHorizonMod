package newhorizon.expand.units.maw;

import mindustry.entities.bullet.BulletType;
import mindustry.entities.bullet.MissileBulletType;
import mindustry.gen.Bullet;

/** The black hole cannon's shell. It does no damage; where it hits something or runs out of range it lets a black hole go. */
public class HoleShellBulletType extends MissileBulletType{
	/** The black hole it releases. */
	public BulletType hole;

	public HoleShellBulletType(float speed, String sprite){
		super(speed, 0f, sprite);
		splashDamage = 0f;
		splashDamageRadius = 0f;
		absorbable = false;
	}

	private void release(Bullet b){
		//Once only, however it ended.
		if(hole == null || b.fdata == 1f) return;
		b.fdata = 1f;
		hole.create(b.owner, b.team, b.x, b.y, b.rotation());
	}

	@Override
	public void hit(Bullet b, float x, float y){
		super.hit(b, x, y);
		release(b);
	}

	@Override
	public void despawned(Bullet b){
		super.despawned(b);
		release(b);
	}
}
