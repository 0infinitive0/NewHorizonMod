package newhorizon.expand.units.maw;

import newhorizon.expand.units.ammo.LightenedStatus;
import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.math.Mathf;
import arc.scene.ui.layout.Table;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.entities.Units;
import mindustry.entities.abilities.Ability;
import mindustry.gen.Unit;
import mindustry.graphics.Layer;

/**
 * A whirlpool round the ship: enemy units on the ground and on the water inside it are dragged in towards the hull while they circle it, and it
 * grinds them down the nearer they get, a good deal faster if they are ships. Flying units are above it. Server side; the spirals are drawn everywhere.
 */
public class WhirlpoolAbility extends Ability{
	public float radius = 300f;
	/** Pull towards the ship per tick at the rim and next to the hull, and the sideways push that makes them circle. */
	public float pullEdge = 0.18f, pullCenter = 0.6f, swirl = 0.35f;
	/** Damage a second next to the ship (it falls towards the rim, down to {@link #rimShare} of it), and the multiple for naval units. */
	public float dps = 600f, rimShare = 0.35f, navalMult = 2.5f;
	public Color color = Color.valueOf("5fd0ff");

	@Override
	public void update(Unit unit){
		if(Vars.net.client() || unit.dead) return;
		float r = radius;
		Units.nearbyEnemies(unit.team, unit.x - r, unit.y - r, r * 2f, r * 2f, u -> {
			if(u.dead || u.isFlying()) return;
			float dst = u.dst(unit);
			if(dst > r + u.hitSize / 2f) return;
			float t = 1f - Mathf.clamp(dst / r);

			//In, and round: heavy things are harder to move, as in the other force fields.
			float mass = Mathf.clamp(300f / LightenedStatus.massOf(u), 0.25f, 1.5f);
			Tmp.v1.set(unit.x - u.x, unit.y - u.y);
			if(Tmp.v1.isZero(0.5f)) return;
			Tmp.v1.nor();
			float force = Mathf.lerp(pullEdge, pullCenter, t * t) * mass;
			u.vel.add(Tmp.v1.x * force, Tmp.v1.y * force);
			u.vel.add(-Tmp.v1.y * swirl * mass * Mathf.clamp(t * 2f), Tmp.v1.x * swirl * mass * Mathf.clamp(t * 2f));

			//Damage over time (it counts the frame time itself), so it is the same at any frame rate.
			u.damageContinuousPierce(dps / 60f * Mathf.lerp(rimShare, 1f, t) * (u.type.naval ? navalMult : 1f));
		});
	}

	@Override
	public void draw(Unit unit){
		if(unit.dead) return;
		Draw.z(Layer.groundUnit - 1f);
		int arms = 3, steps = 26;
		float turn = Time.time * 0.9f;
		for(int a = 0; a < arms; a++){
			float base = turn + a * 360f / arms;
			float px = 0f, py = 0f;
			for(int k = 0; k <= steps; k++){
				float f = k / (float)steps;
				float ang = base + f * 150f;
				float rr = (0.12f + 0.88f * f) * radius;
				float x = unit.x + Angles.trnsx(ang, rr), y = unit.y + Angles.trnsy(ang, rr);
				if(k > 0){
					Draw.color(color, 0.22f * (1f - f * 0.6f));
					Lines.stroke(3.5f * (1f - f * 0.7f) + 0.5f);
					Lines.line(px, py, x, y);
				}
				px = x;
				py = y;
			}
		}
		Draw.color(color, 0.18f);
		Lines.stroke(2f);
		Lines.circle(unit.x, unit.y, radius * (0.96f + 0.02f * Mathf.sin(Time.time, 30f, 1f)));
		Draw.reset();
	}

	@Override
	public void addStats(Table t){
		super.addStats(t);
		t.add(Core.bundle.format("ability.nh-whirlpool.stats", (int)(radius / Vars.tilesize), (int)dps, navalMult)).wrap().width(320f).left();
		t.row();
	}

	@Override
	public String localized(){
		return Core.bundle.get("ability.nh-whirlpool", "Whirlpool");
	}
}
