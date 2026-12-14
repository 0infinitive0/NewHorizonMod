package newhorizon.expand.bullets;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.math.Interp;
import arc.math.Mathf;
import arc.struct.IntSet;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.Bullet;
import mindustry.gen.Unit;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;

/**
 * A sword of light: one swing. The blade starts on one side of where the weapon aims, sweeps across {@link #arc} degrees to the other side in the bullet's
 * life, and everything hostile it passes through (units and buildings, air and ground) is hit once, with the bullet's damage. The blade stays with the
 * unit that swung it, and leaves a fading fan of light where it has been.
 */
public class LaserSwordBulletType extends BulletType{
	/** How long the blade is, from the muzzle. */
	public float length = 100f;
	/** The angle the swing covers, centred on the aim. */
	public float arc = 140f;
	/** How thick the blade is at its thickest layer. */
	public float width = 7f;
	public Color[] colors = {Color.white, Color.white, Color.white};

	/** What one swing remembers: what it has hit already, which way it goes, where its owner was. */
	protected static class Swing{
		final IntSet units = new IntSet(), tiles = new IntSet();
		float base, sign, prev, ownerX, ownerY;
	}

	public LaserSwordBulletType(float damage){
		super(0f, damage);
		lifetime = 12f;
		collides = false;
		collidesTiles = false;
		collidesAir = true;
		collidesGround = true;
		hittable = false;
		absorbable = false;
		reflectable = false;
		keepVelocity = false;
		pierce = true;
		pierceBuilding = true;
		despawnEffect = Fx.none;
		shootEffect = Fx.none;
		smokeEffect = Fx.none;
		hitEffect = Fx.hitLaserBlast;
	}

	@Override
	protected float calculateRange(){
		return Math.max(length, maxRange);
	}

	@Override
	public void init(){
		super.init();
		drawSize = Math.max(drawSize, length * 2.4f);
	}

	/** Where the blade points, {@code f} (0 to 1) of the way through the swing. */
	protected float angleAt(Swing s, float f){
		return s.base + s.sign * (Interp.pow2Out.apply(f) - 0.5f) * arc;
	}

	@Override
	public void init(Bullet b){
		super.init(b);
		Swing s = new Swing();
		s.base = b.rotation();
		s.sign = (b.id & 1) == 0 ? 1f : -1f;
		s.prev = angleAt(s, 0f);
		s.ownerX = b.owner instanceof Unit u ? u.x : b.x;
		s.ownerY = b.owner instanceof Unit u ? u.y : b.y;
		b.data = s;
	}

	@Override
	public void update(Bullet b){
		super.update(b);
		if(!(b.data instanceof Swing s)) return;

		//The blade goes where its owner goes.
		if(b.owner instanceof Unit u && u.isAdded()){
			b.x += u.x - s.ownerX;
			b.y += u.y - s.ownerY;
			s.ownerX = u.x;
			s.ownerY = u.y;
		}

		float cur = angleAt(s, b.fin());
		//Midpoint and half-width of the part of the swing since the last tick (a short angle either way round).
		float delta = Angles.angleDist(s.prev, cur);
		float sgn = Angles.forwardDistance(s.prev, cur) <= Angles.backwardDistance(s.prev, cur) ? 1f : -1f;
		float mid = s.prev + sgn * delta / 2f;
		float half = delta / 2f;
		float reach = length;

		if(!Vars.net.client()){
			final float fmid = mid, fhalf = half;
			Units.nearbyEnemies(b.team, b.x - reach - 40f, b.y - reach - 40f, (reach + 40f) * 2f, (reach + 40f) * 2f, u -> {
				if(u.dead || !u.checkTarget(collidesAir, collidesGround) || s.units.contains(u.id)) return;
				float dist = u.dst(b.x, b.y);
				if(dist > reach + u.hitSize / 2f) return;
				float slack = Mathf.radDeg * (float)Math.atan2(u.hitSize / 2f, Math.max(dist, 1f));
				if(Angles.angleDist(b.angleTo(u), fmid) > fhalf + slack) return;
				s.units.add(u.id);
				hitEntity(b, u, u.health);
				hitEffect.at(u.x, u.y, cur, hitColor);
			});
			if(collidesGround){
				Vars.indexer.eachBlock(null, b.x, b.y, reach + 16f, t -> t.team != b.team && !s.tiles.contains(t.pos()), t -> {
					float dist = t.dst(b.x, b.y);
					float rad = t.hitSize() / 2f;
					if(dist > reach + rad) return;
					float slack = Mathf.radDeg * (float)Math.atan2(rad, Math.max(dist, 1f));
					if(Angles.angleDist(b.angleTo(t), fmid) > fhalf + slack) return;
					s.tiles.add(t.pos());
					t.collision(b);
					hitTile(b, t, t.x, t.y, t.health, true);
				});
			}
		}
		s.prev = cur;
	}

	@Override
	public void draw(Bullet b){
		if(!(b.data instanceof Swing s)) return;
		float cur = angleAt(s, b.fin());
		float fade = Mathf.clamp(b.fout() / 0.3f);
		float start = angleAt(s, 0f);
		Draw.z(Layer.bullet + 1f);

		//The fan the blade has swept, brightest next to the blade.
		float span = Math.abs(cur - start);
		float from = s.sign > 0f ? start : cur;
		Draw.color(colors[0], 0.22f * fade);
		Fill.arc(b.x, b.y, length * 0.97f, span / 360f, from);
		Draw.color(colors[Math.min(1, colors.length - 1)], 0.18f * fade);
		Fill.arc(b.x, b.y, length * 0.8f, span / 360f, from);

		//The blade: layers from the glow to the white core, each thinner than the one under it.
		Tmp.v1.trns(cur, length);
		for(int i = 0; i < colors.length; i++){
			float w = width * (1f - i * 0.3f) * fade;
			Draw.color(colors[i]);
			Lines.stroke(w);
			Lines.line(b.x, b.y, b.x + Tmp.v1.x, b.y + Tmp.v1.y, false);
			Fill.circle(b.x + Tmp.v1.x, b.y + Tmp.v1.y, w / 2f);
		}
		//The guard, a short bar across the base of the blade.
		Draw.color(colors[Math.min(1, colors.length - 1)], fade);
		Tmp.v2.trns(cur + 90f, width * 1.4f);
		Lines.stroke(width * 0.35f);
		Lines.line(b.x - Tmp.v2.x, b.y - Tmp.v2.y, b.x + Tmp.v2.x, b.y + Tmp.v2.y, false);
		Draw.reset();
		Drawf.light(b.x, b.y, b.x + Tmp.v1.x, b.y + Tmp.v1.y, width * 2.2f * fade, colors[0], 0.7f);
	}
}
