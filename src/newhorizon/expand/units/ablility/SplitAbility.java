package newhorizon.expand.units.ablility;

import arc.Core;
import arc.graphics.Color;
import arc.math.Interp;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.scene.ui.layout.Table;
import arc.util.Time;
import mindustry.Vars;
import mindustry.ai.types.CommandAI;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import mindustry.entities.Effect;
import mindustry.entities.Units;
import mindustry.entities.abilities.Ability;
import mindustry.gen.Call;
import mindustry.gen.Sounds;
import mindustry.gen.Unit;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;

/**
 * A unit that divides: when it has been at full health for {@link #delay} ticks it makes a copy of itself, and the two of them are at half of the
 * maximum health (which stays what it was). They get back to full by being mended, and then divide again. There is no limit of its own: it only stops
 * where the game's unit cap stops it (it waits, at full health, until there is room).
 */
public class SplitAbility extends Ability{
	/** Ticks at full health before it divides; this also keeps a new unit from dividing the moment it exists. */
	public float delay = 30f;
	/** How far from the unit the copy appears, and how fast the two are pushed apart. */
	public float spread = 8f, push = 1.2f;
	public Color color = Color.valueOf("7fe0ff");

	protected float timer;

	/**
	 * The flash of a division: a bright burst that shrinks away, a ring that spreads, and a pair of sparks that fly off in the direction the two
	 * pull apart (the effect's rotation). Its colour is the effect's colour.
	 */
	public static final Effect splitFlash = new Effect(26f, 120f, e -> {
		Draw.z(Layer.flyingUnit + 1f);
		float fout = e.fout();
		//Burst: a soft glow behind a hard white core.
		Draw.color(e.color, 0.55f * fout);
		Fill.circle(e.x, e.y, 3f + 9f * e.fin(Interp.pow2Out) );
		Draw.color(Color.white, fout);
		Fill.circle(e.x, e.y, 5f * fout);
		//Ring.
		Draw.color(e.color, fout);
		Lines.stroke(1.6f * fout + 0.3f);
		Lines.circle(e.x, e.y, 4f + 20f * e.fin(Interp.pow3Out));
		//Cross flare, like a camera flash.
		Lines.stroke(1.2f * fout);
		for(int i = 0; i < 4; i++){
			float a = 45f + i * 90f;
			Lines.lineAngle(e.x, e.y, a, 3f + 12f * e.fin(Interp.pow2Out), -4f * e.fin());
		}
		//Sparks along the line the two halves separate on.
		Draw.color(Color.white, e.color, e.fin());
		Lines.stroke(1.4f * fout + 0.2f);
		for(int s = -1; s <= 1; s += 2){
			float d = e.fin(Interp.pow2Out) * 18f;
			Lines.lineAngle(e.x + Angles.trnsx(e.rotation, d * s), e.y + Angles.trnsy(e.rotation, d * s), e.rotation + (s < 0 ? 180f : 0f), 5f * fout);
		}
		Drawf.light(e.x, e.y, 40f * fout + 8f, e.color, 0.6f * fout);
		Draw.reset();
	});

	@Override
	public void update(Unit unit){
		if(Vars.net.client()) return;
		if(unit.dead || unit.health < unit.maxHealth - 0.01f){
			timer = 0f;
			return;
		}
		timer += Time.delta;
		if(timer < delay) return;
		//No room under the unit cap: wait, still ready.
		if(!Units.canCreate(unit.team, unit.type)){
			timer = delay;
			return;
		}
		split(unit);
		timer = 0f;
	}

	/** Makes the copy, and leaves both at half of the maximum health. */
	public Unit split(Unit unit){
		Unit copy = unit.type.create(unit.team);
		float angle = Mathf.random(360f);
		copy.set(unit.x + Mathf.cosDeg(angle) * spread, unit.y + Mathf.sinDeg(angle) * spread);
		copy.rotation = unit.rotation;
		copy.vel.set(unit.vel).add(Mathf.cosDeg(angle) * push, Mathf.sinDeg(angle) * push);
		unit.vel.add(-Mathf.cosDeg(angle) * push, -Mathf.sinDeg(angle) * push);
		float half = unit.maxHealth / 2f;
		unit.health = half;
		copy.health = half;
		copy.add();
		//A copy of a unit that was told to go somewhere goes there too.
		if(unit.controller() instanceof CommandAI from && copy.controller() instanceof CommandAI to){
			if(from.targetPos != null) to.commandPosition(new Vec2(from.targetPos));
			if(from.attackTarget != null) to.commandTarget(from.attackTarget);
		}
		Call.effect(splitFlash, unit.x, unit.y, Mathf.angle(copy.x - unit.x, copy.y - unit.y), color);
		if(!Vars.headless && Sounds.shootArc != null) Sounds.shootArc.at(unit.x, unit.y, 1.6f, 0.5f);
		return copy;
	}

	@Override
	public void addStats(Table t){
		super.addStats(t);
		t.add(Core.bundle.get("ability.nh-split.stats", "At full health it divides in two, each at half health (the maximum stays), as far as the unit cap allows.")).wrap().width(300f).left();
		t.row();
	}

	@Override
	public String localized(){
		return Core.bundle.get("ability.nh-split", "Divide");
	}

	@Override
	public Ability copy(){
		SplitAbility a = (SplitAbility)super.copy();
		a.timer = 0f;
		return a;
	}
}
