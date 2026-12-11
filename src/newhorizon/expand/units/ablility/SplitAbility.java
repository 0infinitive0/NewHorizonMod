package newhorizon.expand.units.ablility;

import arc.Core;
import arc.graphics.Color;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.scene.ui.layout.Table;
import arc.util.Time;
import mindustry.Vars;
import mindustry.ai.types.CommandAI;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.abilities.Ability;
import mindustry.gen.Call;
import mindustry.gen.Unit;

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
		Call.effect(Fx.hitLaserBlast, unit.x, unit.y, 0f, color);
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
