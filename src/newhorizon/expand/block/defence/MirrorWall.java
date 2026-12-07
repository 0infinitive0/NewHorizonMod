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
				beam.create(this, team, hx + nx * 2f, hy + ny * 2f, out, Math.max(0f, b.damage) * reflectShare, 1f, 1f, null);
			}finally{
				depth--;
			}

			float taken = b.type.pierceArmor ? dmg : Damage.applyArmor(dmg, armor);
			damage(b.team, taken * takenShare);
			return true;
		}
	}
}
