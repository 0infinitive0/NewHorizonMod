package newhorizon.expand.block.defence;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.Vars;
import mindustry.entities.Effect;
import mindustry.entities.Units;
import mindustry.game.Team;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.type.StatusEffect;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;
import newhorizon.expand.block.nuke.MineBlock;

import static mindustry.Vars.tilesize;

/**
 * A mine that stops a group instead of hurting it. When an enemy ground unit steps on it, or it is destroyed by anything, every enemy unit (on
 * the ground or in the air) within {@link #freezeRadius} gets {@link #lock} for {@link #freezeTime} ticks: it cannot move and cannot shoot. The
 * mine is used up. It is not a target (see {@link MineBlock}) but can be destroyed.
 */
public class TemporalMine extends MineBlock{
	public float freezeRadius = 5f * tilesize;
	/** Five minutes. */
	public float freezeTime = 60f * 60f * 5f;
	public StatusEffect lock;
	public Color glow = Color.valueOf("7fd8ff");

	public final Effect burst = new Effect(40f, 200f, e -> {
		Draw.color(glow, Color.white, e.fout() * 0.5f);
		Lines.stroke(e.fout() * 3f + 0.5f);
		Lines.circle(e.x, e.y, e.finpow() * e.rotation);
		Draw.alpha(e.fout() * 0.25f);
		Fill.circle(e.x, e.y, e.finpow() * e.rotation);
	});

	public TemporalMine(String name){
		super(name);
		blastDamage = 0f;
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.range, freezeRadius / tilesize, StatUnit.blocks);
		stats.add(Stat.abilities, "[accent]" + (int)(freezeTime / 3600f) + " min[]");
	}

	@Override
	public void drawPlace(int x, int y, int rotation, boolean valid){
		super.drawPlace(x, y, rotation, valid);
		Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, freezeRadius, glow);
	}

	/** Freezes every enemy of {@code team} within the radius of a point; returns how many were frozen. */
	public int freeze(Team team, float x, float y){
		int[] n = {0};
		if(lock == null) return 0;
		Units.nearbyEnemies(team, x - freezeRadius - 16f, y - freezeRadius - 16f, freezeRadius * 2f + 32f, freezeRadius * 2f + 32f, u -> {
			if(u.dead() || !u.within(x, y, freezeRadius + u.hitSize / 2f)) return;
			u.apply(lock, freezeTime);
			n[0]++;
		});
		return n[0];
	}

	public class TemporalMineBuild extends MineBuild{
		@Override
		public void onDestroyed(){
			burst.at(x, y, freezeRadius, glow);
			if(Vars.net.client()) return;
			freeze(team, x, y);
		}

		@Override
		public void draw(){
			Draw.rect(block.region, x, y);
			Draw.z(Layer.block + 0.2f);
			Draw.color(glow, 0.5f + 0.5f * Mathf.absin(Time.time + id * 7f, 40f, 1f));
			Fill.circle(x, y, 1.1f);
			Draw.reset();
		}
	}
}
