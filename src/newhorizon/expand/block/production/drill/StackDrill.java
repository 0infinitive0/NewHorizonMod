package newhorizon.expand.block.production.drill;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Strings;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.content.UnitTypes;
import mindustry.gen.Building;
import mindustry.gen.Iconc;
import mindustry.gen.Unit;
import mindustry.graphics.Layer;
import mindustry.graphics.Pal;
import mindustry.type.Category;
import mindustry.world.blocks.payloads.Payload;
import mindustry.world.blocks.payloads.UnitPayload;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatCat;
import newhorizon.util.ui.BarExtend;

import static mindustry.type.ItemStack.with;

/**
 * A drill that is upgraded by feeding it units. A base game Mega that flies (or is carried by a payload conveyor) into it is used up, and the
 * drill goes up one level: the mining speed of the Mega is added to the drill's own, the way a Mega mines ore (harder ore is slower). The level
 * and the added speed are saved with the drill. At {@link #maxLevel} it takes no more.
 *
 * <p>Only the base game's Mega can be fed: it is the one unit of its family that mines (its upgrades, the Quad and the Oct, do not).
 */
public class StackDrill extends AdaptDrill{
	public static final Stat feedStat = new Stat("nh-stack-feed", StatCat.function);

	/** Level at which the drill takes no more units. */
	public int maxLevel = 100;
	/** How much more power it uses with each level, as a share of its base use. */
	public float powerPerLevel = 0.03f;

	public StackDrill(String name){
		super(name);
		requirements(Category.production, with(Items.titanium, 150, Items.silicon, 120, Items.graphite, 80, Items.thorium, 60, Items.plastanium, 20));
		size = 3;
		health = 640;
		//every ore up to thorium (hardness 4)
		mineTier = 5;
		mineSpeed = 1.5f;
		mineCount = 1;
		powerConsBase = 180f;
		itemCapacity = 30;
		acceptsPayload = true;
	}

	/** Whether this unit may be fed to a drill of {@code team}. */
	public boolean feedable(Unit unit, mindustry.game.Team team){
		return unit != null && unit.type == UnitTypes.mega && unit.team == team;
	}

	/** Items a second a unit of this mining speed mines of an item of this hardness: the game's own mining time (50 ticks plus 15 a hardness). */
	public static float unitRate(float unitMineSpeed, float hardness){
		return 60f * unitMineSpeed / (50f + 15f * hardness);
	}

	@Override
	public void setBars(){
		super.setBars();
		addBar("nh-level", (StackDrillBuild e) -> new BarExtend(
			() -> Core.bundle.format("nh.bar.stack-level", e.level, maxLevel, Strings.autoFixed(e.unitSpeed, 2)),
			() -> e.level >= maxLevel ? Pal.heal : Pal.accent,
			() -> e.level / (float)maxLevel,
			Iconc.add + ""));
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(feedStat, Core.bundle.format("stat.nh-stack-feed.value", UnitTypes.mega.localizedName, maxLevel, Strings.autoFixed(UnitTypes.mega.mineSpeed, 2)));
	}

	public class StackDrillBuild extends AdaptDrillBuild{
		/** Units fed so far, and the sum of their mining speeds. */
		public int level;
		public float unitSpeed;

		@Override
		public boolean acceptPayload(Building source, Payload p){
			return p instanceof UnitPayload && level < maxLevel && feedable(((UnitPayload)p).unit, team);
		}

		@Override
		public void handlePayload(Building source, Payload p){
			if(!(p instanceof UnitPayload) || level >= maxLevel) return;
			Unit unit = ((UnitPayload)p).unit;
			level++;
			unitSpeed += unit.type.mineSpeed;
			Fx.spawn.at(x, y);
		}

		/** What the fed units add to the drill's own speed (the drill's speed is multiplied by this plus its own ore factor, see the parent's output). */
		@Override
		public float boostScl(){
			if(dominantItem == null) return 0f;
			float hardMul = getMineSpeedHardnessMul(dominantItem);
			float extra = unitRate(unitSpeed, dominantItem.hardness) / mineSpeed;
			return boostMul * boostFinalMul * (hardMul + extra);
		}

		@Override
		public float getPowerCons(){
			return canOutput() ? (powerConsBase * (1f + powerPerLevel * level) * powerConsMul + powerConsExtra) / 60f : 0f;
		}

		@Override
		public void drawMining(){
			if(dominantItem == null) return;
			float r = 10f + Mathf.absin(8f, 1f);
			Draw.color(dominantItem.color, Color.white, 0.2f);
			Draw.alpha(warmup);
			Lines.stroke(1.4f);
			Lines.square(x, y, r, arc.util.Time.time * 1.4f * warmup);
			Lines.square(x, y, r * 0.65f, -arc.util.Time.time * 1.9f * warmup);
			Draw.reset();
		}

		@Override
		public void draw(){
			super.draw();
			//ten pips along the bottom edge, one lit for every ten levels
			Draw.z(Layer.blockOver - 3f);
			float w = size * 8f;
			for(int i = 0; i < 10; i++){
				Draw.color(i < level / 10 ? Pal.accent : Pal.darkestGray);
				Fill.square(x - w / 2f + 3.2f + i * (w - 6.4f) / 9f, y - w / 2f + 3f, 1.1f);
			}
			Draw.reset();
		}

		@Override
		public byte version(){
			return (byte)(super.version() + 1);
		}

		@Override
		public void write(Writes write){
			super.write(write);
			write.i(level);
			write.f(unitSpeed);
		}

		@Override
		public void read(Reads read, byte revision){
			super.read(read, revision);
			if(revision >= 1){
				level = read.i();
				unitSpeed = read.f();
			}
		}
	}
}
