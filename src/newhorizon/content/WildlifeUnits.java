package newhorizon.content;

import arc.graphics.Color;
import arc.struct.Seq;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.gen.MechUnit;
import mindustry.gen.UnitEntity;
import mindustry.gen.UnitWaterMove;
import mindustry.type.StatusEffect;
import newhorizon.expand.units.wildlife.Wildlife;
import newhorizon.expand.units.wildlife.WildlifeAI;
import newhorizon.expand.units.wildlife.WildlifeType;

/**
 * Silicon-based wildlife: three glassy, crystalline herd animals. They are harmless, graze in herds and run from gunfire, they belong to the
 * neutral team (see {@link Wildlife}) and they leave silicon, titanium and thorium when killed. {@link Wildlife} spawns them over time: on land, on the water and in the air.
 */
public class WildlifeUnits{
	public static final Seq<WildlifeType> all = new Seq<>();
	public static WildlifeType glassling, quartzGrazer, geodeStrider;
	public static WildlifeType glassfin, prismRay, glimmerwing, prismCondor;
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

		//Water: a small shoal fish and a big, slow ray.
		glassfin = animal(new WildlifeType("glassfin"){{
			habitat = WildlifeType.Habitat.water;
			health = 60f;
			speed = 1.0f;
			hitSize = 8f;
			weight = 75f;
			herdMin = 4;
			herdMax = 6;
			deathExplosionEffect = Fx.pulverizeSmall;
		}});
		glassfin.drop(Items.silicon, 0.9f, 1, 3).drop(Items.titanium, 0.3f, 1, 2);

		prismRay = animal(new WildlifeType("prism-ray"){{
			habitat = WildlifeType.Habitat.water;
			health = 900f;
			armor = 4f;
			speed = 0.5f;
			hitSize = 26f;
			weight = 25f;
			herdMin = 1;
			herdMax = 2;
			trailLength = 10;
			waveTrailX = 5f;
			waveTrailY = -14f;
			deathExplosionEffect = Fx.pulverizeMedium;
		}});
		prismRay.drop(Items.silicon, 1f, 6, 10).drop(Items.titanium, 0.8f, 4, 8).drop(Items.thorium, 0.5f, 2, 5);

		//Air: a small flock flyer and a big, lone one.
		glimmerwing = animal(new WildlifeType("glimmerwing"){{
			habitat = WildlifeType.Habitat.air;
			health = 35f;
			speed = 2.2f;
			hitSize = 7f;
			weight = 75f;
			herdMin = 4;
			herdMax = 7;
			deathExplosionEffect = Fx.pulverizeSmall;
		}});
		glimmerwing.drop(Items.silicon, 0.9f, 1, 3).drop(Items.titanium, 0.3f, 1, 2);

		prismCondor = animal(new WildlifeType("prism-condor"){{
			habitat = WildlifeType.Habitat.air;
			health = 500f;
			armor = 2f;
			speed = 1.3f;
			hitSize = 20f;
			weight = 25f;
			herdMin = 1;
			herdMax = 2;
			deathExplosionEffect = Fx.pulverizeMedium;
		}});
		prismCondor.drop(Items.silicon, 1f, 5, 9).drop(Items.titanium, 0.7f, 3, 6).drop(Items.thorium, 0.4f, 2, 4);
	}

	/** The settings every animal shares: no weapons, no orders, no unit cap. */
	private static WildlifeType animal(WildlifeType t){
		switch(t.habitat){
			case land -> t.constructor = MechUnit::create;
			case water -> {
				t.constructor = UnitWaterMove::create;
				t.naval = true;
				t.accel = 0.08f;
				t.drag = 0.14f;
				t.rotateSpeed = 3f;
			}
			case air -> {
				t.constructor = UnitEntity::create;
				t.flying = true;
				t.lowAltitude = true;
				t.engineSize = 0f;
				t.accel = 0.08f;
				t.drag = 0.04f;
				t.rotateSpeed = 6f;
				//A shot-down flyer crashes, and a crash would hurt whoever is below it.
				t.crashDamageMultiplier = 0f;
			}
		}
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
		if(t.habitat == WildlifeType.Habitat.land) t.rotateSpeed = 8f;
		all.add(t);
		return t;
	}
}
