package newhorizon.expand.bullets;

import arc.graphics.Color;
import mindustry.entities.bullet.MissileBulletType;
import mindustry.gen.Bullet;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;

/** A homing missile that is drawn as one (see {@link MissileDraw}) rather than as a sprite scaled to a few pixels. */
public class AAMissileBulletType extends MissileBulletType{
	public float missileLength = 14f, missileWidth = 5f;
	public Color noseColor = Color.white;
	public Color bodyColor = Color.valueOf("cfd6e6");
	public Color finColor = Color.valueOf("7d8599");

	public AAMissileBulletType(float speed, float damage){
		super(speed, damage);
		drawSize = 120f;
	}

	@Override
	public void draw(Bullet b){
		drawTrail(b);
		arc.graphics.g2d.Draw.z(Layer.bullet + 0.5f);
		MissileDraw.draw(b.x, b.y, b.rotation(), missileLength, missileWidth, bodyColor, noseColor, finColor, trailColor, b.time);
		Drawf.light(b.x, b.y, 24f, trailColor, 0.5f);
	}
}
