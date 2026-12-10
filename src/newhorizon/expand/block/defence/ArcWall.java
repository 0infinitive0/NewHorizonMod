package newhorizon.expand.block.defence;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.math.Angles;
import arc.util.Time;
import mindustry.Vars;
import mindustry.entities.Lightning;
import mindustry.entities.Units;
import mindustry.gen.Teamc;
import mindustry.graphics.Drawf;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

import static mindustry.Vars.tilesize;

/**
 * A wall that fights back with arcs of lightning, paid for from its power store. Every {@link #reload} ticks, when an enemy is within {@link #range} and
 * the store has {@link #cost} power, it sends {@link #arcs} bolts of {@link #damage} at the nearest one (a bolt hurts whatever it touches, flyers too); and when
 * it is hit it answers at once, as far as the cooldown {@link #answerDelay} allows. With an empty store it is a plain wall.
 */
public class ArcWall extends PowerWall{
	public float range = 11f * tilesize;
	public float reload = 30f;
	/** Ticks between two answers to being hit. */
	public float answerDelay = 12f;
	public float damage = 34f;
	public int arcs = 2, length = 14;
	/** Power per volley of bolts. */
	public float cost = 100f;
	public Color arcColor = Color.valueOf("b58cff");

	public ArcWall(String name){
		super(name);
		storeColor = arcColor;
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.range, range / tilesize, StatUnit.blocks);
		stats.add(Stat.damage, damage * arcs, StatUnit.none);
		stats.add(Stat.reload, 60f / reload, StatUnit.perSecond);
	}

	@Override
	public void drawPlace(int x, int y, int rotation, boolean valid){
		super.drawPlace(x, y, rotation, valid);
		Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, range, arcColor);
	}

	public class ArcWallBuild extends PowerWallBuild{
		public float reloadCounter, answerCounter;

		/** Sends a volley at the nearest enemy unit in range if the store can pay; returns whether it did. */
		public boolean zap(){
			if(Vars.net.client() || store < cost) return false;
			Teamc target = Units.closestTarget(team, x, y, range, u -> !u.dead());
			if(target == null) return false;
			spend(cost);
			float angle = Angles.angle(x, y, target.getX(), target.getY());
			for(int i = 0; i < arcs; i++) Lightning.create(team, arcColor, damage, x, y, angle + (i - (arcs - 1) / 2f) * 14f, length);
			flash = 1f;
			return true;
		}

		@Override
		public float handleDamage(float amount){
			if(amount > 0f && answerCounter <= 0f && zap()) answerCounter = answerDelay;
			return amount;
		}

		@Override
		public void updateTile(){
			super.updateTile();
			answerCounter = Math.max(0f, answerCounter - Time.delta);
			reloadCounter += Time.delta;
			if(reloadCounter >= reload && timer(0, 5f)){
				if(zap()) reloadCounter = 0f;
			}
		}
	}
}
