package newhorizon.expand.block.weather;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.scene.ui.layout.Table;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.Building;
import mindustry.gen.Sounds;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import mindustry.ui.Styles;
import mindustry.world.Block;
import mindustry.world.meta.BlockGroup;
import mindustry.world.meta.Env;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;
import newhorizon.NewHorizon;
import newhorizon.expand.block.nuke.NukeTargeting;

import static mindustry.Vars.tilesize;

/**
 * Makes weather on a spot of the map. Its menu has one button per ability (Meteor Strike, Lightning Storm, Napalm Rain, Tornado, Earthquake, Blizzard, Plague Fog, Ion Storm, Meteor Shower, Fog of War, Wind Blast, Tidal Wave); a button closes the
 * menu and starts picking a spot (see {@link NukeTargeting}), and a click within {@link #range} fires that ability there. Every ability shares one
 * cooldown, {@link #cooldownTime}, that starts when any of them is used. It needs power to fire.
 *
 * <p>Two configurations drive it, so the server and every client agree: an {@code Integer} picks the ability, and the spot fires it: a {@code Vec2}
 * (the spot alone) or a {@code Vec2[]} (the spot, and in the x of the second the heading the player turned the storm to; see {@link NukeTargeting.Preview}).
 * Both run on every machine (the storm is created everywhere so it can be seen; each storm only does damage on the server).
 */
public class WeatherCrafter extends Block{
	/** How far from the crafter a spot may be, in world units. */
	public float range = 180f * tilesize;
	/** Ticks of lockout after any ability. */
	public float cooldownTime = 60f * 60f * 3f;
	/** The abilities, in the order of the buttons; {@link #storms}, {@link #icons} and {@link #labels} line up with it. */
	public BulletType[] storms = {};
	/** How each ability looks (its colour tints the beam), lined up with {@link #storms}. */
	public newhorizon.expand.bullets.weather.WeatherLook[] looks = new newhorizon.expand.bullets.weather.WeatherLook[12];
	public String[] labels = {"meteor", "lightning", "napalm", "tornado", "earthquake", "blizzard", "plague", "ion", "shower", "fog", "wind", "tide"};
	public TextureRegion[] icons = new TextureRegion[12];
	public TextureRegion topRegion;
	public Color glow = Color.valueOf("8fd3ff");

	public WeatherCrafter(String name){
		super(name);
		size = 4;
		update = true;
		solid = true;
		hasPower = true;
		configurable = true;
		group = BlockGroup.none;
		envEnabled = Env.any;
		saveConfig = false;

		config(Integer.class, (WeatherCrafterBuild b, Integer ability) -> {
			if(ability >= 0 && ability < storms.length) b.selected = ability;
		});
		config(Vec2.class, (WeatherCrafterBuild b, Vec2 spot) -> b.fire(spot));
		config(Vec2[].class, (WeatherCrafterBuild b, Vec2[] pick) -> {
			if(pick.length == 0) return;
			if(pick.length > 1 && Float.isFinite(pick[1].x)) b.heading = Mathf.mod(pick[1].x, 360f);
			b.fire(pick[0]);
		});
	}

	@Override
	public void load(){
		super.load();
		topRegion = Core.atlas.find(name + "-top");
		for(int i = 0; i < icons.length; i++) icons[i] = Core.atlas.find(NewHorizon.name("weather-" + labels[i]));
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.range, range / tilesize, StatUnit.blocks);
		stats.add(Stat.cooldownTime, cooldownTime / 60f, StatUnit.seconds);
	}

	@Override
	public void setBars(){
		super.setBars();
		addBar("nh-weather-cooldown", (WeatherCrafterBuild b) -> new Bar(
			() -> b.cooldown > 0f ? Core.bundle.format("nh.weather.cooldown", (int)Math.ceil(b.cooldown / 60f)) : Core.bundle.get("nh.weather.ready"),
			() -> b.cooldown > 0f ? Pal.remove : Pal.heal,
			() -> 1f - b.cooldown / cooldownTime
		));
	}

	@Override
	public TextureRegion[] icons(){
		return new TextureRegion[]{region, topRegion};
	}

	@Override
	public void drawPlace(int x, int y, int rotation, boolean valid){
		super.drawPlace(x, y, rotation, valid);
		Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, range, glow);
	}

	public class WeatherCrafterBuild extends Building{
		/** Ticks until the next ability can be used; zero means ready. */
		public float cooldown;
		public int selected;
		/** The way the last storm was turned to, in degrees: a tornado walks along it and meteors fall along it. The picker starts from it, and the default is straight down the screen, as the meteors have always fallen. */
		public float heading = 295f;
		/** Spins up while it is working a storm, for the glow. */
		public float charge;

		public boolean ready(){
			return cooldown <= 0f && efficiency > 0.5f;
		}

		/** Fires the selected ability at a spot; ignored when it is not ready or the spot is out of range. */
		public void fire(Vec2 spot){
			if(!ready() || selected < 0 || selected >= storms.length || storms[selected] == null) return;
			if(spot == null || dst(spot.x, spot.y) > range) return;
			cooldown = cooldownTime;
			charge = 1f;
			//The heading is part of the configuration, so every machine has the same one.
			storms[selected].create(this, team, spot.x, spot.y, heading);
			newhorizon.expand.bullets.weather.WeatherFx.beam.at(x, y, 0f, looks[selected] == null ? glow : looks[selected].glow, new Vec2(spot));
			Sounds.explosion.at(spot.x, spot.y, 0.9f);
		}

		@Override
		public void updateTile(){
			cooldown = Math.max(0f, cooldown - Time.delta * (efficiency > 0.5f ? 1f : 0f));
			charge = Mathf.lerpDelta(charge, 0f, 0.01f);
		}

		/** How the picker shows ability {@code index}: its radius, and its heading if it has one. */
		public NukeTargeting.Preview preview(int index){
			newhorizon.expand.bullets.weather.Storm storm = storms[index] instanceof newhorizon.expand.bullets.weather.Storm st ? st : null;
			Color c = looks[index] == null ? glow : looks[index].glow;
			if(storm == null) return new NukeTargeting.Preview(0f, false, 0f, heading, c);
			return new NukeTargeting.Preview(storm.stormRadius(), storm.directional(), storm.stormReach(), heading, c);
		}

		@Override
		public void buildConfiguration(Table table){
			table.table(Styles.black6, t -> {
				t.margin(8f);
				t.defaults().left().padBottom(4f);
				t.label(() -> efficiency <= 0.5f ? Core.bundle.get("nh.weather.nopower") : cooldown > 0f ?
					Core.bundle.format("nh.weather.cooldown", (int)Math.ceil(cooldown / 60f)) : Core.bundle.get("nh.weather.ready")).width(260f).wrap().row();
				for(int i = 0; i < storms.length; i++){
					int index = i;
					t.button(b -> {
						b.image(icons[index]).size(32f).padRight(8f);
						b.add(Core.bundle.get("nh.weather." + labels[index])).growX().left();
					}, Styles.defaultt, () -> {
						configure(index);
						NukeTargeting.begin(this, range, preview(index));
					}).size(260f, 44f).disabled(b -> !ready());
					if(i % 2 == 1 || i == storms.length - 1) t.row();
				}
			});
		}

		@Override
		public void drawConfigure(){
			Draw.color(glow, 0.8f);
			Lines.stroke(1.5f);
			Lines.circle(x, y, range);
			Draw.reset();
		}

		@Override
		public void draw(){
			Draw.rect(region, x, y);
			Draw.z(Layer.blockOver);
			Draw.rect(topRegion, x, y);
			float f = cooldown > 0f ? charge : 0.35f + 0.25f * Mathf.absin(Time.time, 60f, 1f);
			if(efficiency > 0.5f){
				Draw.z(Layer.blockOver + 0.1f);
				Draw.color(cooldown > 0f ? Pal.remove : glow, f);
				Draw.rect(topRegion, x, y);
				Draw.color();
			}
		}

		@Override
		public void write(Writes write){
			super.write(write);
			write.f(cooldown);
			write.b(selected);
			write.f(heading);
		}

		@Override
		public byte version(){
			return 1;
		}

		@Override
		public void read(Reads read, byte revision){
			super.read(read, revision);
			cooldown = read.f();
			selected = read.b();
			if(revision >= 1) heading = read.f();
		}
	}
}
