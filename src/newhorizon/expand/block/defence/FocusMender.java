package newhorizon.expand.block.defence;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.gen.Building;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.logic.Ranged;
import mindustry.world.Block;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

import static mindustry.Vars.tilesize;

/**
 * A mender that heals one block at a time, and fast. It picks the most damaged block (by its fraction of health) of its team in range and keeps
 * to it until that block is whole again or gone, then looks for the next. Every {@link #reload} ticks it heals the target for
 * {@link #healPercent} of its maximum health; an optional boost item makes it faster.
 */
public class FocusMender extends Block{
	public float reload = 10f;
	public float healPercent = 12f;
	public float range = 13f * tilesize;
	public float useTime = 400f;
	public float boostMultiplier = 2.5f;
	public Color beamColor = Color.valueOf("84f491");
	public TextureRegion topRegion;
	public final int timerUse, timerPick;

	public FocusMender(String name){
		super(name);
		solid = true;
		update = true;
		hasPower = true;
		canOverdrive = true;
		timerUse = timers++;
		timerPick = timers++;
		group = mindustry.world.meta.BlockGroup.projectors;
		envEnabled |= mindustry.world.meta.Env.space;
	}

	@Override
	public void load(){
		super.load();
		topRegion = Core.atlas.find(name + "-top");
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.range, range / tilesize, StatUnit.blocks);
		stats.add(Stat.repairSpeed, healPercent * 60f / reload, StatUnit.percent);
	}

	@Override
	public void drawPlace(int x, int y, int rotation, boolean valid){
		super.drawPlace(x, y, rotation, valid);
		Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, range, beamColor);
	}

	public class FocusMenderBuild extends Building implements Ranged{
		public Building target;
		public float charge, heat, boost;

		@Override
		public float range(){
			return range;
		}

		/** The most damaged block in range, other than one that is already being looked after as well as it can. */
		protected Building pick(){
			Building[] best = {null};
			float[] frac = {1f};
			Vars.indexer.eachBlock(team, x, y, range, b -> b.damaged() && !b.dead() && !b.isHealSuppressed(), b -> {
				float f = b.health / b.maxHealth;
				if(f < frac[0]){
					frac[0] = f;
					best[0] = b;
				}
			});
			return best[0];
		}

		protected boolean keep(Building b){
			return b != null && b.isValid() && b.team == team && b.damaged() && b.within(this, range + b.block.size * tilesize / 2f) && !b.isHealSuppressed();
		}

		@Override
		public void updateTile(){
			boost = Mathf.lerpDelta(boost, optionalEfficiency, 0.1f);
			if(!keep(target)) target = null;
			if(target == null && timer(timerPick, 12f)) target = pick();

			boolean active = target != null && efficiency > 0.01f;
			heat = Mathf.lerpDelta(heat, active ? 1f : 0f, 0.08f);
			if(!active) return;

			charge += delta() * efficiency * (1f + boost * (boostMultiplier - 1f));
			if(charge >= reload){
				charge %= reload;
				target.heal(target.maxHealth * healPercent / 100f);
				Fx.healBlockFull.at(target.x, target.y, target.block.size, beamColor, target.block);
				if(optionalEfficiency > 0f && timer(timerUse, useTime)) consume();
			}
		}

		@Override
		public void drawSelect(){
			Drawf.dashCircle(x, y, range, beamColor);
			if(target != null) Drawf.selected(target, beamColor);
		}

		@Override
		public void draw(){
			super.draw();
			if(topRegion != null && topRegion.found()){
				Draw.color(beamColor, heat);
				Draw.rect(topRegion, x, y);
				Draw.color();
			}
			if(target != null && heat > 0.02f && target.isValid()){
				Draw.z(Layer.power + 1f);
				Draw.color(beamColor, heat * (0.55f + 0.25f * Mathf.absin(Time.time, 10f, 1f)));
				Lines.stroke(2f * heat);
				Lines.line(x, y, target.x, target.y);
				Lines.stroke(0.8f * heat);
				Draw.color(Color.white, heat * 0.6f);
				Lines.line(x, y, target.x, target.y);
				Draw.reset();
			}
		}
	}
}
