package newhorizon.expand.units.maw;

import newhorizon.expand.units.ammo.LightenedStatus;
import arc.Core;
import arc.graphics.Color;
import arc.math.Mathf;
import arc.scene.ui.layout.Table;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.entities.Effect;
import mindustry.entities.Units;
import mindustry.entities.abilities.Ability;
import mindustry.game.Team;
import mindustry.gen.Call;
import mindustry.gen.Unit;

/**
 * A burst of water out from the ship every few seconds, once there is something in reach: every enemy on the ground or the water takes damage
 * (more of it nearer the ship, a good deal more if it is a ship) and is thrown back, and enemy buildings take damage too. Flyers are above it.
 */
public class WaveBurstAbility extends Ability{
	public float reload = 360f;
	public float radius = 380f;
	/** Damage to a unit next to the ship, which falls to {@link #rimShare} of it at the rim; naval units take {@link #navalMult} times as much. */
	public float damage = 1400f, rimShare = 0.5f, navalMult = 2.5f;
	/** Damage to an enemy building next to the ship. */
	public float buildingDamage = 900f;
	/** How hard units are thrown out (a speed, before their mass counts). */
	public float knock = 9f;
	public Color color = Color.valueOf("8fe3ff");

	protected float timer;

	@Override
	public Ability copy(){
		WaveBurstAbility copy = (WaveBurstAbility)super.copy();
		copy.timer = 0f;
		return copy;
	}

	@Override
	public void update(Unit unit){
		if(Vars.net.client() || unit.dead) return;
		timer = Math.min(reload, timer + Time.delta);
		if(timer < reload) return;
		//It waits for something to hit and starts again from the moment it goes off.
		if(Units.closestTarget(unit.team, unit.x, unit.y, radius * 0.92f, u -> !u.isFlying(), b -> true) == null) return;
		timer = 0f;
		burst(unit);
	}

	public void burst(Unit unit){
		Team team = unit.team;
		Units.nearbyEnemies(team, unit.x - radius, unit.y - radius, radius * 2f, radius * 2f, u -> {
			if(u.dead || u.isFlying()) return;
			float dst = u.dst(unit);
			if(dst > radius + u.hitSize / 2f) return;
			float f = Mathf.lerp(1f, rimShare, Mathf.clamp(dst / radius));
			u.damage(damage * f * (u.type.naval ? navalMult : 1f));
			Tmp.v1.set(u.x - unit.x, u.y - unit.y);
			if(Tmp.v1.isZero(0.5f)) Tmp.v1.set(1f, 0f);
			Tmp.v1.nor().scl(knock * f * Mathf.clamp(300f / LightenedStatus.massOf(u), 0.25f, 1.5f));
			u.vel.add(Tmp.v1);
		});
		Vars.indexer.eachBlock(null, unit.x, unit.y, radius, b -> b.team != team && b.team != Team.derelict, b -> {
			float f = Mathf.lerp(1f, rimShare, Mathf.clamp(b.dst(unit) / radius));
			b.damage(team, buildingDamage * f);
		});
		Call.effect(MawFx.waveBurst, unit.x, unit.y, radius, color);
		Effect.shake(5f, 30f, unit.x, unit.y);
	}

	@Override
	public void addStats(Table t){
		super.addStats(t);
		t.add(Core.bundle.format("ability.nh-wave-burst.stats", (int)(radius / Vars.tilesize), (int)damage, navalMult, (int)(reload / 60f))).wrap().width(320f).left();
		t.row();
	}

	@Override
	public String localized(){
		return Core.bundle.get("ability.nh-wave-burst", "Wave burst");
	}
}
