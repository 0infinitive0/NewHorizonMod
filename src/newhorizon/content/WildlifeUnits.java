package newhorizon.content;

import arc.graphics.Color;
import arc.struct.Seq;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.gen.MechUnit;
import mindustry.type.StatusEffect;
import newhorizon.expand.units.wildlife.Wildlife;
import newhorizon.expand.units.wildlife.WildlifeAI;
import newhorizon.expand.units.wildlife.WildlifeType;

/**
 * Silicon-based wildlife: three glassy, crystalline herd animals. They are harmless, graze in herds and run from gunfire, they belong to the
 * neutral team (see {@link Wildlife}) and they leave silicon, titanium and thorium when killed. {@link Wildlife} spawns them over time.
 */
public class WildlifeUnits{
	public static final Seq<WildlifeType> all = new Seq<>();
	public static WildlifeType glassling, quartzGrazer, geodeStrider;
	/** Fast running: what a fright does to an animal. */
	public static StatusEffect startled;

	public static void load(){
		startled = new StatusEffect("startled"){{
			color = Color.valueOf("bfe9e4");
			speedMultiplier = 1.8f;
			effect = Fx.none;
		}};

		glassling = animal(new WildlifeType("glassling"){{
			health = 40f;
			speed = 0.95f;
			hitSize = 7f;
			weight = 55f;
			herdMin = 3;
			herdMax = 5;
			deathExplosionEffect = Fx.pulverizeSmall;
		}});
		glassling.drop(Items.silicon, 0.9f, 1, 3).drop(Items.titanium, 0.3f, 1, 2);

		quartzGrazer = animal(new WildlifeType("quartz-grazer"){{
			health = 180f;
			speed = 0.55f;
			hitSize = 11f;
			weight = 35f;
			herdMin = 2;
			herdMax = 4;
			deathExplosionEffect = Fx.pulverizeMedium;
		}});
		quartzGrazer.drop(Items.silicon, 1f, 2, 5).drop(Items.titanium, 0.6f, 1, 3).drop(Items.thorium, 0.15f, 1, 2);

		geodeStrider = animal(new WildlifeType("geode-strider"){{
			health = 650f;
			armor = 3f;
			speed = 0.4f;
			hitSize = 18f;
			weight = 10f;
			herdMin = 1;
			herdMax = 2;
			deathExplosionEffect = Fx.pulverizeMedium;
		}});
		geodeStrider.drop(Items.silicon, 1f, 6, 10).drop(Items.titanium, 0.8f, 4, 8).drop(Items.thorium, 0.5f, 2, 5);
	}

	/** The settings every animal shares: no weapons, no orders, no unit cap. */
	private static WildlifeType animal(WildlifeType t){
		t.constructor = MechUnit::create;
		t.aiController = WildlifeAI::new;
		t.outlineColor = Color.valueOf("1b2a2c");
		t.range = 40f;
		t.maxRange = 40f;
		t.canAttack = false;
		t.playerControllable = false;
		t.logicControllable = false;
		t.useUnitCap = false;
		t.isEnemy = false;
		t.createWreck = false;
		t.alwaysUnlocked = true;
		t.mechStepParticles = false;
		t.rotateSpeed = 8f;
		all.add(t);
		return t;
	}
}
