package newhorizon.expand.units.maw;

import mindustry.entities.bullet.BulletType;
import mindustry.entities.bullet.MissileBulletType;
import mindustry.gen.Bullet;

/**
 * The black hole cannon's shell. It does no damage; however it ends (it hits a unit or a block, runs out of range or is shot down) it lets go of
 * a black hole where it was.
 */
public class HoleShellBulletType extends MissileBulletType{
	/** The black hole it releases. */
	public BulletType hole;

	public HoleShellBulletType(float speed, String sprite){
		super(speed, 0f, sprite);
		splashDamage = 0f;
		splashDamageRadius = 0f;
		absorbable = false;
	}

	/** Called whenever the shell leaves the world, whatever ended it (a hit on a block, for one, does not go through the usual hit). */
	@Override
	public void removed(Bullet b){
		super.removed(b);
		if(hole == null || b.fdata == 1f) return;
		b.fdata = 1f;
		hole.create(b.owner, b.team, b.x, b.y, b.rotation());
	}
}
