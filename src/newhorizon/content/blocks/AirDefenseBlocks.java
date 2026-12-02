package newhorizon.content.blocks;

import arc.graphics.Color;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.content.StatusEffects;
import mindustry.entities.bullet.MissileBulletType;
import mindustry.entities.pattern.ShootAlternate;
import mindustry.type.Category;
import mindustry.world.blocks.defense.turrets.ItemTurret;
import mindustry.world.draw.DrawTurret;
import mindustry.world.meta.Env;
import newhorizon.expand.block.defence.LureBeacon;

import static mindustry.type.ItemStack.with;

/**
 * Two anti-air blocks made of base game items, researched in the Serpulo tree: the AA Missile Battery, a long-range salvo turret that shoots
 * air units only, and the Lure Beacon, which draws enemy air units to itself.
 */
public class AirDefenseBlocks{
	public static ItemTurret aaMissileBattery;
	public static LureBeacon lureBeacon;

	/** Ripple's range. */
	public static final float batteryRange = 290f;

	private static MissileBulletType missile(float speed, float damage, float splash, float radius, float homing, Color color){
		MissileBulletType b = new MissileBulletType(speed, damage){{
			width = 7f;
			height = 11f;
			lifetime = batteryRange / speed * 1.15f;
			homingPower = homing;
			homingRange = 120f;
			splashDamage = splash;
			splashDamageRadius = radius;
			collidesGround = false;
			collidesTiles = false;
			trailColor = color;
			backColor = color;
			frontColor = Color.white;
			trailLength = 12;
			trailWidth = 1.6f;
			weaveScale = 7f;
			weaveMag = 0.6f;
			hitEffect = Fx.flakExplosion;
			despawnEffect = Fx.flakExplosion;
			shootEffect = Fx.shootSmall;
			smokeEffect = Fx.shootSmallSmoke;
		}};
		return b;
	}

	public static void load(){
		aaMissileBattery = new ItemTurret("aa-missile-battery"){{
			requirements(Category.turret, with(Items.titanium, 220, Items.silicon, 180, Items.graphite, 100, Items.thorium, 100, Items.plastanium, 80));
			size = 3;
			health = 1400;
			armor = 4f;
			envEnabled = Env.any;
			range = batteryRange;
			reload = 90f;
			rotateSpeed = 6f;
			recoil = 2.5f;
			inaccuracy = 5f;
			targetAir = true;
			targetGround = false;
			shoot = new ShootAlternate(6f){{
				shots = 6;
				shotDelay = 4f;
				barrels = 3;
			}};
			shootSound = mindustry.gen.Sounds.shootMissileLarge;
			coolant = consumeCoolant(0.2f);
			drawer = new DrawTurret();

			ammo(
				Items.graphite, missile(5.4f, 22f, 26f, 28f, 0.16f, Color.valueOf("cfd6e6")),
				Items.silicon, new MissileBulletType(5.8f, 26f){{
					width = 7f;
					height = 11f;
					lifetime = batteryRange / 5.8f * 1.15f;
					homingPower = 0.26f;
					homingRange = 140f;
					splashDamage = 34f;
					splashDamageRadius = 32f;
					reloadMultiplier = 1.2f;
					collidesGround = false;
					collidesTiles = false;
					trailColor = backColor = Color.valueOf("8a94b8");
					frontColor = Color.white;
					trailLength = 12;
					trailWidth = 1.6f;
					hitEffect = Fx.flakExplosion;
					despawnEffect = Fx.flakExplosion;
					shootEffect = Fx.shootSmall;
					smokeEffect = Fx.shootSmallSmoke;
				}},
				Items.pyratite, new MissileBulletType(5.4f, 22f){{
					width = 7f;
					height = 11f;
					lifetime = batteryRange / 5.4f * 1.15f;
					homingPower = 0.16f;
					homingRange = 120f;
					splashDamage = 30f;
					splashDamageRadius = 34f;
					status = StatusEffects.burning;
					statusDuration = 60f * 4f;
					makeFire = true;
					collidesGround = false;
					collidesTiles = false;
					trailColor = backColor = Color.valueOf("ff9a3c");
					frontColor = Color.white;
					trailLength = 12;
					trailWidth = 1.6f;
					hitEffect = Fx.blastExplosion;
					despawnEffect = Fx.blastExplosion;
					shootEffect = Fx.shootSmall;
					smokeEffect = Fx.shootSmallSmoke;
				}}
			);
		}};

		lureBeacon = new LureBeacon("lure-beacon"){{
			requirements(Category.turret, with(Items.titanium, 120, Items.silicon, 100, Items.thorium, 80, Items.plastanium, 40));
			health = 2600;
			armor = 10f;
			range = 50f * 8f;
			consumePower(4f);
		}};
	}
}
