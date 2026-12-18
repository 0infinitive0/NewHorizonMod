package newhorizon.expand.units.torpedo;

import arc.math.Mathf;
import mindustry.entities.Units;
import mindustry.entities.bullet.ExplosionBulletType;
import mindustry.gen.Bullet;
import mindustry.gen.WaterMovec;

/** A torpedo's warhead: an ordinary blast, and on top of it {@link #navalDamage} more to every ship in the blast. */
public class TorpedoBlastBulletType extends ExplosionBulletType{
	/** Extra damage to naval units at the centre of the blast; it falls off with distance like the blast itself. */
	public float navalDamage = 0f;

	public TorpedoBlastBulletType(float splashDamage, float radius){
		super(splashDamage, radius);
	}

	@Override
	public void createSplashDamage(Bullet b, float x, float y){
		super.createSplashDamage(b, x, y);
		if(navalDamage <= 0f || splashDamageRadius <= 0f) return;
		float r = splashDamageRadius;
		Units.nearbyEnemies(b.team, x - r, y - r, r * 2f, r * 2f, u -> {
			if(!(u instanceof WaterMovec) || u.dead || !u.checkTarget(collidesAir, collidesGround)) return;
			float dst = Math.max(0f, u.dst(x, y) - u.hitSize / 2f);
			if(dst > r) return;
			u.damage(navalDamage * b.damageMultiplier() * Mathf.lerp(1f - dst / r, 1f, 0.4f));
		});
	}
}
