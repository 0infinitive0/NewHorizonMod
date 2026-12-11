package newhorizon.expand.units.ablility;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.math.Interp;
import arc.math.Mathf;
import arc.math.Rand;
import arc.scene.ui.layout.Table;
import mindustry.Vars;
import mindustry.ai.UnitStance;
import mindustry.ai.types.CommandAI;
import mindustry.entities.Units;
import mindustry.entities.Effect;
import mindustry.entities.abilities.Ability;
import mindustry.game.Team;
import mindustry.gen.Call;
import mindustry.gen.Unit;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;

/**
 * The unit can blow itself up: everything hostile within {@link #radius} takes as much damage as the unit has health left, and the unit is gone. It happens
 * when the Self destruct button (a {@link SelfDestructStance}) is turned on for a commanded unit, or when the player who flies it presses the key.
 */
public class SelfDestructAbility extends Ability{
	/** How far the explosion reaches. */
	public float radius = 60f;
	/** The Self destruct button; a unit under a Command AI explodes when it is on. */
	public UnitStance stance;
	public Color color = Color.valueOf("7fe0ff");

	private static final Rand rand = new Rand();

	/** The explosion: a blinding flash, two rings, a cross flare and sparks flying outwards. The rotation is the radius. */
	public static final Effect blast = new Effect(40f, 400f, e -> {
		float r = e.rotation;
		float fout = e.fout();
		Draw.z(Layer.flyingUnit + 2f);
		Draw.color(e.color, 0.45f * fout);
		Fill.circle(e.x, e.y, r * 0.9f * e.fin(Interp.pow2Out));
		Draw.color(Color.white, fout * fout);
		Fill.circle(e.x, e.y, r * 0.45f * Mathf.curve(e.fout(), 0.4f, 1f));
		Draw.color(e.color, fout);
		Lines.stroke(3f * fout + 0.4f);
		Lines.circle(e.x, e.y, r * e.fin(Interp.pow3Out));
		Lines.stroke(1.6f * fout);
		Lines.circle(e.x, e.y, r * 0.6f * e.fin(Interp.pow2Out));
		for(int i = 0; i < 4; i++){
			Lines.lineAngle(e.x, e.y, 45f + i * 90f, r * 0.3f + r * 0.9f * e.fin(Interp.pow2Out), -r * 0.5f * e.fin());
		}
		rand.setSeed(e.id);
		Draw.color(Color.white, e.color, e.fin());
		Lines.stroke(1.8f * fout + 0.2f);
		for(int i = 0; i < 14; i++){
			float a = rand.random(360f), d = e.fin(Interp.pow3Out) * r * rand.random(0.7f, 1.4f);
			Lines.lineAngle(e.x + Angles.trnsx(a, d), e.y + Angles.trnsy(a, d), a, 3f + 6f * fout);
		}
		Drawf.light(e.x, e.y, r * 2.2f * fout + 10f, e.color, 0.8f * fout);
		Draw.reset();
	});

	/** The self-destruct ability of the unit, or null. */
	public static SelfDestructAbility of(Unit unit){
		if(unit == null) return null;
		for(Ability a : unit.abilities) if(a instanceof SelfDestructAbility s) return s;
		return null;
	}

	@Override
	public void update(Unit unit){
		if(Vars.net.client() || unit.dead) return;
		if(stance != null && unit.controller() instanceof CommandAI ai && ai.hasStance(stance)) detonate(unit);
	}

	/** Blows the unit up: its remaining health as damage to every enemy in reach (units and buildings), then it is destroyed. Server only. */
	public void detonate(Unit unit){
		if(Vars.net.client() || unit.dead || !unit.isAdded()) return;
		float damage = unit.health;
		//Everything in reach takes the whole of it, with no fall-off towards the edge, and armour does not count.
		Units.nearbyEnemies(unit.team, unit.x - radius, unit.y - radius, radius * 2f, radius * 2f, u -> {
			if(u.within(unit.x, unit.y, radius + u.hitSize / 2f)) u.damagePierce(damage);
		});
		Vars.indexer.eachBlock(null, unit.x, unit.y, radius, b -> b.team != unit.team && b.team != Team.derelict, b -> b.damage(unit.team, damage));
		Call.effect(blast, unit.x, unit.y, radius, color);
		Effect.shake(3f, 12f, unit.x, unit.y);
		unit.kill();
	}

	@Override
	public void addStats(Table t){
		super.addStats(t);
		t.add(Core.bundle.format("ability.nh-self-destruct.stats", (int)(radius / Vars.tilesize))).wrap().width(300f).left();
		t.row();
	}

	@Override
	public String localized(){
		return Core.bundle.get("ability.nh-self-destruct", "Self destruct");
	}
}
