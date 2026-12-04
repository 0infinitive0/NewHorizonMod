package newhorizon.expand.bullets;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import mindustry.Vars;
import mindustry.entities.Units;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import mindustry.graphics.Layer;
import mindustry.type.UnitType;
import newhorizon.content.nuke.NukeFx;
import newhorizon.expand.bullets.nuke.ZoneBulletType;

/**
 * A radiation nuke fired as a missile. It looks like the armed nuke ({@link #sprite}), flies all the way to where the target will be and goes off
 * there: a blast of {@link #blastRadius} that gives every <b>enemy</b> unit and structure in reach {@link #dose} of its maximum health at once,
 * then the fallout zone ({@link #zone}), which also hurts enemies only. Nothing of the shooter's own side is touched.
 *
 * <p>Nothing can intercept it: it is not hittable (point defense cannot target it), not absorbable (force fields do not stop it) and not reflectable.
 */
public class NavalNukeBulletType extends BasicBulletType{
	/** The unit whose sprite the missile is drawn with (the armed radiation nuke). */
	public UnitType sprite;
	public float blastRadius = 85f;
	/** The share of its maximum health the blast takes from every enemy in reach. */
	public float dose = 0.15f;
	public Color blastColor = Color.valueOf("9bff4a");
	/** The fallout the blast leaves; made with {@code enemiesOnly} so it spares the shooter's side. */
	public ZoneBulletType zone;
	/** How large the sprite is drawn, as a multiple of its natural size. */
	public float spriteScale = 1.4f;

	public NavalNukeBulletType(float speed){
		super(speed, 0f);
		collides = false;
		collidesTiles = false;
		collidesAir = false;
		collidesGround = false;
		scaleLife = true;
		hittable = false;
		absorbable = false;
		reflectable = false;
		keepVelocity = false;
		hitEffect = despawnEffect = mindustry.content.Fx.none;
		shootEffect = mindustry.content.Fx.shootBig;
		smokeEffect = mindustry.content.Fx.shootBigSmoke;
		trailColor = Color.valueOf("9bff4a");
		trailLength = 24;
		trailWidth = 2.4f;
		drawSize = 120f;
	}

	@Override
	public void draw(Bullet b){
		drawTrail(b);
		TextureRegion region = sprite == null ? null : sprite.region;
		if(region == null || !region.found()) return;
		Draw.z(Layer.bullet + 1f);
		Draw.color(Color.white);
		float w = region.width * Draw.scl * spriteScale, h = region.height * Draw.scl * spriteScale;
		Draw.rect(region, b.x, b.y, w, h, b.rotation() - 90f);
		//the engine
		Draw.color(trailColor, 0.8f);
		Draw.z(Layer.bullet);
		mindustry.graphics.Drawf.light(b.x, b.y, 40f, trailColor, 0.4f);
		Draw.reset();
	}

	@Override
	public void despawned(Bullet b){
		super.despawned(b);
		blast(b);
	}

	/** The blast and its fallout (public so a test can set one off). */
	public void blast(Bullet b){
		float x = b.x, y = b.y;
		NukeFx.blast.at(x, y, blastRadius, blastColor);
		//Bullets are simulated on every side, so the fallout is made on every side; the damage only on the server.
		if(zone != null) zone.create(null, b.team, x, y, 0f);
		if(Vars.net.client()) return;

		Team team = b.team;
		Units.nearbyEnemies(team, x - blastRadius - 40f, y - blastRadius - 40f, (blastRadius + 40f) * 2f, (blastRadius + 40f) * 2f, u -> {
			if(!u.dead() && u.within(x, y, blastRadius + u.hitSize / 2f)) u.damagePierce(u.maxHealth * dose);
		});
		Units.nearbyBuildings(x, y, blastRadius, build -> {
			if(build.team != team && build.team != Team.derelict && build.dst(x, y) <= blastRadius) build.damagePierce(build.maxHealth * dose);
		});
	}
}
