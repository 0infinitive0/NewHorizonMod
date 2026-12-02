package newhorizon.expand.block.defence;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.ai.types.CommandAI;
import mindustry.entities.Units;
import mindustry.entities.units.AIController;
import mindustry.gen.Building;
import mindustry.graphics.Drawf;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.meta.Env;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

/**
 * A block that draws enemy air units to itself. While it has power, every enemy flying unit in range that an AI flies (a wave, an enemy base's
 * unit; not a unit a player commands) and that can attack buildings is told to go for the beacon first: its main target is set to it, ahead of the
 * core, turrets and generators the base game's flying AI would pick. It does not shoot: it is a tough bait for turrets to cover.
 */
public class LureBeacon extends Block{
	/** How far it reaches, in world units. */
	public float range = 400f;
	/** Ticks between two rounds of luring; shorter than the time an AI takes to choose another target. */
	public float interval = 5f;

	/** The AI's main target is a protected field with no setter (the base game's own {@code commandTarget} does nothing). */
	private static final java.lang.reflect.Field targetField;
	static{
		java.lang.reflect.Field f = null;
		try{
			f = AIController.class.getDeclaredField("target");
			f.setAccessible(true);
		}catch(Throwable ignored){
		}
		targetField = f;
	}

	public LureBeacon(String name){
		super(name);
		size = 2;
		update = true;
		solid = true;
		hasPower = true;
		envEnabled = Env.any;
		priority = mindustry.entities.TargetPriority.turret;
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.range, range / 8f, StatUnit.blocks);
	}

	@Override
	public void setBars(){
		super.setBars();
		addBar("nh-lure", (LureBeaconBuild b) -> new Bar(() -> Core.bundle.format("bar.nh-lure", b.lured), () -> Pal.accent, () -> Mathf.clamp(b.lured / 10f)));
	}

	@Override
	public void drawPlace(int x, int y, int rotation, boolean valid){
		super.drawPlace(x, y, rotation, valid);
		Drawf.dashCircle(x * 8f + offset, y * 8f + offset, range, Pal.accent);
	}

	public class LureBeaconBuild extends Building{
		/** How many units it turned on itself at its last round. */
		public int lured;
		protected float clock;

		@Override
		public void updateTile(){
			clock += Time.delta;
			if(clock < interval) return;
			clock = 0f;
			if(efficiency <= 0.5f || targetField == null){
				lured = 0;
				return;
			}
			int[] count = {0};
			Units.nearbyEnemies(team, x - range, y - range, range * 2f, range * 2f, u -> {
				if(u.dead() || !u.isFlying() || !u.type.targetGround || !u.within(this, range)) return;
				if(u.controller() instanceof CommandAI || !(u.controller() instanceof AIController)) return;
				try{
					targetField.set(u.controller(), this);
				}catch(Throwable e){
					return;
				}
				count[0]++;
			});
			lured = count[0];
		}

		@Override
		public void drawSelect(){
			Drawf.dashCircle(x, y, range, Pal.accent);
		}

		@Override
		public void draw(){
			super.draw();
			if(efficiency > 0.5f){
				Draw.z(mindustry.graphics.Layer.blockOver);
				Draw.color(Pal.accent);
				Draw.alpha(0.5f + 0.4f * Mathf.absin(Time.time, 30f, 1f));
				Lines.stroke(1.2f);
				Lines.circle(x, y, size * 4f + 1f + Mathf.absin(Time.time, 30f, 2.5f));
				Draw.reset();
			}
		}
	}
}
