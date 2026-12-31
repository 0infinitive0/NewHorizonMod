package newhorizon.expand.block.chronos;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.entities.Units;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.gen.Bullet;
import mindustry.gen.Groups;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.type.StatusEffect;
import mindustry.world.Block;
import mindustry.world.meta.Env;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;
import newhorizon.content.chronos.ChronosColor;

import static mindustry.Vars.tilesize;

/**
 * A dome in which time runs slow for enemy bullets: they cover only {@link #slow} of their usual distance each tick, and last
 * that much longer, so they take their time and still do not reach any further. Nothing is destroyed. Friendly bullets pass untouched.
 * With a {@link #unitStatus}, enemy units inside are slowed as well.
 *
 * <p>With {@link #longerLife} off the bullets age as they always do, so they run out where they hang and reach far less far: with
 * {@link #slow} near nothing, as the Inertia Field has it, what enters goes no further.
 */
public class TimeDilationField extends Block{
	public float range = 150f;
	/** Speed of an enemy bullet inside the dome, as a share of its normal speed. */
	public float slow = 0.25f;
	/** Whether a slowed bullet lasts longer to make up for it, and so reaches as far as ever. */
	public boolean longerLife = true;
	/** Kept on every enemy unit inside, to slow it; null for a dome that only slows bullets. */
	public StatusEffect unitStatus;
	/** The colors of the dome, and whether it shows a clock face (otherwise rings closing on the middle). */
	public Color color = ChronosColor.chrono, lightColor = ChronosColor.chronoLight;
	public boolean clockFace = true;

	public TimeDilationField(String name){
		super(name);
		update = true;
		solid = true;
		hasPower = true;
		envEnabled = Env.any;
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.range, range / tilesize, StatUnit.blocks);
		stats.add(Stat.speedIncrease, "-" + Mathf.round((1f - slow) * 100f) + "% bullet speed");
		if(unitStatus != null) stats.add(Stat.speedIncrease, "-" + Mathf.round((1f - unitStatus.speedMultiplier) * 100f) + "% enemy unit speed and fire rate");
	}

	@Override
	public void drawPlace(int x, int y, int rotation, boolean valid){
		super.drawPlace(x, y, rotation, valid);
		Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, range, color);
	}

	public class TimeDilationFieldBuild extends Building{
		public float warmup, spin;

		@Override
		public void updateTile(){
			warmup = Mathf.lerpDelta(warmup, efficiency > 0.01f ? 1f : 0f, 0.04f);
			spin += warmup * Time.delta;
			if(efficiency <= 0.01f) return;
			dilate();
			slowUnits();
		}

		/** Keeps {@link #unitStatus} on every enemy unit inside; it wears off a moment after one leaves or the power goes. */
		public void slowUnits(){
			if(unitStatus == null) return;
			Units.nearbyEnemies(team, x - range, y - range, range * 2f, range * 2f, u -> {
				if(u.team != Team.derelict && u.within(this, range)) u.apply(unitStatus, 10f);
			});
		}

		/** Slows every enemy bullet inside the dome. Returns how many. */
		public int dilate(){
			int[] count = {0};
			Groups.bullet.intersect(x - range, y - range, range * 2f, range * 2f, b -> {
				//One that has only just been fired has not moved yet: there is no step to take back from it.
				if(!affects(b) || b.time <= 0f || !b.within(this, range)) return;
				count[0]++;

				//Taking back part of this tick's step, and part of this tick's age, is what makes time run slow in here.
				float back = (1f - slow) * Time.delta;
				b.x -= b.vel.x * back;
				b.y -= b.vel.y * back;
				if(longerLife) b.time = Math.max(0f, b.time - back);
			});
			return count[0];
		}

		/** Only enemy bullets that actually travel: beams and the like are not bullets in flight. */
		protected boolean affects(Bullet b){
			return b.team != team && b.type.speed > 0.2f && b.type.absorbable && b.vel.len() > 0.05f;
		}

		@Override
		public void drawSelect(){
			Drawf.dashCircle(x, y, range, color);
		}

		@Override
		public void draw(){
			super.draw();
			if(warmup < 0.01f) return;

			Draw.z(Layer.shields);
			Draw.color(color, 0.07f * warmup);
			Fill.circle(x, y, range);
			Draw.color(lightColor, 0.55f * warmup);
			Lines.stroke(1.8f);
			Lines.circle(x, y, range);

			if(!clockFace){
				//Rings that close on the middle, slower and slower, and never get there.
				for(int i = 0; i < 3; i++){
					float f = (spin / 240f + i / 3f) % 1f;
					Draw.color(color, 0.35f * warmup * Math.min(1f, 4f * (1f - f)) * Math.min(1f, 4f * f));
					Lines.stroke(1.2f);
					Lines.circle(x, y, range * (1f - 0.8f * f * (2f - f)));
				}
				Draw.reset();
				return;
			}

			//Tick marks and two hands at different speeds, like a clock face.
			Draw.color(color, 0.4f * warmup);
			Lines.stroke(1f);
			for(int i = 0; i < 12; i++){
				float a = i * 30f;
				float len = i % 3 == 0 ? 10f : 5f;
				Lines.lineAngle(x + Mathf.cosDeg(a) * (range - len), y + Mathf.sinDeg(a) * (range - len), a, len);
			}
			Draw.color(ChronosColor.gold, 0.7f * warmup);
			Lines.stroke(1.6f);
			Lines.lineAngle(x, y, -spin * 1.5f, range * 0.85f);
			Lines.lineAngle(x, y, -spin * 0.125f, range * 0.55f);
			Draw.reset();
		}
	}
}
