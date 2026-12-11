package newhorizon.expand.block.defence;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Mathf;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.gen.Building;
import mindustry.graphics.Layer;
import mindustry.Vars;
import mindustry.ui.Bar;
import mindustry.ui.Fonts;
import newhorizon.util.graphic.DrawFunc;
import mindustry.world.blocks.defense.Wall;

/**
 * A wall that adapts to being hit: for every point of damage that reaches it, its maximum health grows by {@link #growth} points (and it is healed by
 * as much, so a blow costs it only the rest), with no limit. What it has grown stays, is saved, and is not lost when it is mended. A wall that has seen a
 * lot of fighting is a much bigger wall.
 */
public class AdaptedWall extends Wall{
	/** Maximum health gained per point of damage taken. */
	public float growth = 0.5f;
	/** Whether the current and maximum health are written on the wall when the view is close. */
	public boolean showHealthText = true;
	public Color adaptColor = Color.valueOf("9cf0a8");

	public AdaptedWall(String name){
		super(name);
		update = true;
	}

	@Override
	public void setBars(){
		super.setBars();
		//The health bar says how much it has now and how much it can have, as numbers.
		addBar("health", (AdaptedWallBuild b) -> new Bar(
			() -> arc.Core.bundle.format("nh.adapted.health", (int)Math.ceil(b.health), (int)b.maxHealth),
			() -> mindustry.graphics.Pal.health,
			b::healthf
		).blink(Color.white));
		addBar("adapted", (AdaptedWallBuild b) -> new Bar(
			() -> arc.Core.bundle.format("nh.adapted.bar", (int)b.grown),
			() -> adaptColor,
			//The share of its maximum health that it has grown.
			() -> b.grown / (health + b.grown)
		));
	}

	/** A number written short: 950, 12.4k, 1.3m. */
	public static String shortNumber(float v){
		if(v >= 1_000_000f) return arc.util.Strings.fixed(v / 1_000_000f, 1) + "m";
		if(v >= 10_000f) return arc.util.Strings.fixed(v / 1000f, 1) + "k";
		return String.valueOf((int)Math.ceil(v));
	}

	public class AdaptedWallBuild extends WallBuild{
		/** Maximum health gained so far. */
		public float grown;
		public float flash;

		/** Sets the wall's maximum health to what it was built with and what it has grown. */
		public void applyGrowth(){
			maxHealth = block.health + grown;
		}

		@Override
		public float handleDamage(float amount){
			if(amount <= 0f) return amount;
			float gain = amount * growth;
			if(gain > 0f){
				grown += gain;
				applyGrowth();
				flash = 1f;
				//The blow costs it only what it did not turn into growth.
				return amount - gain;
			}
			return amount;
		}

		@Override
		public void updateTile(){
			flash = Math.max(0f, flash - Time.delta / 25f);
		}

		@Override
		public void draw(){
			super.draw();
			Draw.z(Layer.blockOver);
			float f = grown / (block.health + grown);
			Draw.color(adaptColor, 0.04f + 0.2f * f + flash * 0.4f);
			Fill.rect(x, y, size * 8f - 6f, size * 8f - 6f);
			Draw.reset();
			//Its health, written on it, once the view is close enough to read.
			if(showHealthText && Vars.renderer.getScale() > 2.5f){
				DrawFunc.overlayText(Fonts.outline, shortNumber(health) + "/" + shortNumber(maxHealth), x, y, 0f, 0f, 0.18f, health < maxHealth * 0.35f ? Color.scarlet : Color.white, false, true);
			}
		}

		@Override
		public void write(Writes write){
			super.write(write);
			write.f(grown);
		}

		@Override
		public void read(Reads read, byte revision){
			super.read(read, revision);
			grown = read.f();
			applyGrowth();
		}
	}
}
