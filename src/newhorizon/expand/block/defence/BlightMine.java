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
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;
import newhorizon.content.spore.SporeContent;
import newhorizon.expand.block.nuke.MineBlock;
import newhorizon.expand.units.spore.BlightInfection;

import static mindustry.Vars.tilesize;

/**
 * A mine that infects instead of hurting. When an enemy ground unit steps on it, or it is destroyed by anything, every enemy unit (on the
 * ground or in the air) within {@link #infectRadius} gets Blight with {@link #stacks} stacks: stacked damage over time, a drift towards the
 * closest unit of its own team to spread it, and a burst of Spore Motes for the mine's team when it dies. It does no direct damage and is used up.
 * It is not a target (see {@link MineBlock}) but can be destroyed.
 */
public class BlightMine extends MineBlock{
	public float infectRadius = 6f * tilesize;
	public int stacks = 3;
	public Color glow = Color.valueOf("f2b13a");

	public final Effect burst = new Effect(46f, 220f, e -> {
		Draw.color(glow, Color.valueOf("7a4a12"), e.fin());
		Lines.stroke(e.fout() * 3f + 0.5f);
		Lines.circle(e.x, e.y, e.finpow() * e.rotation);
		Draw.alpha(e.fout() * 0.22f);
		Fill.circle(e.x, e.y, e.finpow() * e.rotation);
	});

	public BlightMine(String name){
		super(name);
		blastDamage = 0f;
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.range, infectRadius / tilesize, StatUnit.blocks);
		stats.add(Stat.abilities, "[accent]" + Mathf.round(stacks) + " Blight[]");
	}

	@Override
	public void drawPlace(int x, int y, int rotation, boolean valid){
		super.drawPlace(x, y, rotation, valid);
		Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, infectRadius, glow);
	}

	/** Infects every enemy of {@code team} within the radius of a point; returns how many hosts it reached. */
	public int infect(Team team, float x, float y){
		int[] n = {0};
		Units.nearbyEnemies(team, x - infectRadius - 16f, y - infectRadius - 16f, infectRadius * 2f + 32f, infectRadius * 2f + 32f, u -> {
			if(u.dead() || u.team == Team.derelict || !u.within(x, y, infectRadius + u.hitSize / 2f)) return;
			//Blight is the status; the stacks are bookkeeping (a negative blast id always counts as a new blast).
			u.apply(SporeContent.blight, 60f * 10f);
			for(int i = 0; i < stacks; i++) BlightInfection.infect(u, team, -1);
			if(SporeContent.carriesBlight(u)) n[0]++;
		});
		return n[0];
	}

	public class BlightMineBuild extends MineBuild{
		@Override
		public void onDestroyed(){
			burst.at(x, y, infectRadius, glow);
			if(Vars.net.client()) return;
			infect(team, x, y);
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
