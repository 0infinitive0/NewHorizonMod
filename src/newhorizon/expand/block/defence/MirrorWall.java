package newhorizon.expand.block.defence;

import arc.math.Mathf;
import mindustry.entities.Damage;
import mindustry.entities.bullet.ContinuousBulletType;
import mindustry.entities.bullet.LaserBulletType;
import mindustry.gen.Bullet;
import mindustry.world.blocks.defense.Wall;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

import static mindustry.Vars.tilesize;

/**
 * A wall that sends laser beams back. A laser stops at it (it absorbs lasers, as a plastanium wall does) and a new beam leaves the face that was
 * hit, mirrored about that face, owned by the wall's team, so it hits whoever fired. It only reflects lasers and continuous lasers: a rail shot,
 * lightning or a plain bullet hits it like any wall. The wall itself takes only a {@link #takenShare} of a beam's damage.
 */
public class MirrorWall extends Wall{
	/** The beam that leaves the wall: only its look and length matter, the damage comes from the beam that was reflected. */
	public LaserBulletType beam;
	/** How much of the damage of the beam that came in leaves again. */
	public float reflectShare = 0.8f;
	/** How much of a beam's damage the wall itself takes. */
	public float takenShare = 0.2f;
	/** Two mirrors facing each other would bounce a beam for ever: this many bounces in a row at most. */
	public int maxDepth = 4;

	private static int depth;
	/** The laser that stands for each continuous beam type that has been reflected (so it keeps that beam's colours and size). */
	private static final java.util.Map<mindustry.entities.bullet.BulletType, LaserBulletType> copies = new java.util.HashMap<>();

	public MirrorWall(String name){
		super(name);
		absorbLasers = true;
	}

	public static boolean isLaser(mindustry.entities.bullet.BulletType type){
		return type instanceof LaserBulletType || type instanceof ContinuousBulletType;
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.damageMultiplier, reflectShare * 100f, StatUnit.percent);
	}

	/**
	 * The beam that leaves the wall for an incoming one: a laser goes back as the same laser (same type, so the same colours, width and length);
	 * a continuous beam as a laser copy of it; anything else as {@link #beam}.
	 */
	public LaserBulletType reflected(mindustry.entities.bullet.BulletType type){
		if(type instanceof LaserBulletType) return (LaserBulletType)type;
		if(!(type instanceof ContinuousBulletType)) return beam;
		LaserBulletType copy = copies.get(type);
		if(copy == null){
			ContinuousBulletType c = (ContinuousBulletType)type;
			arc.graphics.Color[] colors = c instanceof mindustry.entities.bullet.ContinuousLaserBulletType ? ((mindustry.entities.bullet.ContinuousLaserBulletType)c).colors
				: c instanceof mindustry.entities.bullet.ContinuousFlameBulletType ? ((mindustry.entities.bullet.ContinuousFlameBulletType)c).colors : null;
			float w = c instanceof mindustry.entities.bullet.ContinuousLaserBulletType ? ((mindustry.entities.bullet.ContinuousLaserBulletType)c).width
				: c instanceof mindustry.entities.bullet.ContinuousFlameBulletType ? ((mindustry.entities.bullet.ContinuousFlameBulletType)c).width : 14f;
			MirrorBeamBulletType mb = new MirrorBeamBulletType(0f);
			if(c instanceof mindustry.entities.bullet.ContinuousLaserBulletType){
				mindustry.entities.bullet.ContinuousLaserBulletType cl = (mindustry.entities.bullet.ContinuousLaserBulletType)c;
				mb.strokeFrom = cl.strokeFrom;
				mb.strokeTo = cl.strokeTo;
				mb.oscScl = cl.oscScl;
				mb.oscMag = cl.oscMag;
			}
			copy = mb;
			copy.length = c.length > 0f ? c.length : beam.length;
			//As wide as the beam that came in, not wider and not thinner.
			copy.width = w;
			copy.lifetime = beam.lifetime;
			copy.hitColor = c.hitColor;
			copy.hitEffect = c.hitEffect == null || c.hitEffect == mindustry.content.Fx.none ? beam.hitEffect : c.hitEffect;
			copy.shootEffect = copy.smokeEffect = copy.despawnEffect = mindustry.content.Fx.none;
			copy.collidesAir = c.collidesAir;
			copy.collidesGround = c.collidesGround;
			if(colors != null && colors.length > 0){
				arc.graphics.Color[] three = new arc.graphics.Color[3];
				for(int i = 0; i < 3; i++) three[i] = colors[Math.min(i, colors.length - 1)];
				copy.colors = three;
			}else{
				copy.colors = beam.colors;
			}
			copy.init();
			copies.put(type, copy);
		}
		return copy;
	}

	/** The time at which a ray from {@code p} with the direction {@code v} enters the slab {@code lo..hi}. */
	private static float entry(float p, float v, float lo, float hi){
		if(Math.abs(v) < 0.00001f) return -Float.MAX_VALUE;
		return Math.min((lo - p) / v, (hi - p) / v);
	}

	public class MirrorWallBuild extends WallBuild{
		@Override
		public boolean collision(Bullet b){
			if(beam == null || depth >= maxDepth || !isLaser(b.type)) return super.collision(b);

			float ang = b.rotation();
			float vx = Mathf.cosDeg(ang), vy = Mathf.sinDeg(ang);
			float half = size * tilesize / 2f;
			float tx = entry(b.x, vx, x - half, x + half);
			float ty = entry(b.y, vy, y - half, y + half);
			//Entered through a vertical face (left or right) or a horizontal one.
			boolean side = tx > ty;
			float t = Math.max(tx, ty);
			float hx = b.x + vx * t, hy = b.y + vy * t;
			float nx = side ? -Math.signum(vx) : 0f, ny = side ? 0f : -Math.signum(vy);
			float out = side ? 180f - ang : -ang;

			float dmg = b.type.buildingDamage(b);
			depth++;
			try{
				reflected(b.type).create(this, team, hx + nx * 2f, hy + ny * 2f, out, Math.max(0f, b.damage) * reflectShare, 1f, 1f, null);
			}finally{
				depth--;
			}

			float taken = b.type.pierceArmor ? dmg : Damage.applyArmor(dmg, armor);
			damage(b.team, taken * takenShare);
			return true;
		}
	}
}
