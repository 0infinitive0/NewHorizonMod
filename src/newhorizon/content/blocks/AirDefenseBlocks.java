package newhorizon.content.blocks;

import arc.graphics.Color;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.content.StatusEffects;
import mindustry.entities.bullet.BasicBulletType;
import newhorizon.expand.bullets.AAMissileBulletType;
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

	/** 50 tiles; a Ripple reaches 36. */
	public static final float batteryRange = 400f;
	/** How fast the missiles fly, and how hard and how far they turn toward a target. */
	public static final float missileSpeed = 9f, homingPower = 0.6f, homingRange = 220f;

	private static AAMissileBulletType missile(float damage, float splash, float radius, Color color, Color nose){
		AAMissileBulletType b = new AAMissileBulletType(missileSpeed, damage){{
			lifetime = batteryRange / missileSpeed * 1.15f;
			homingPower = AirDefenseBlocks.homingPower;
			homingRange = AirDefenseBlocks.homingRange;
			splashDamage = splash;
			splashDamageRadius = radius;
			collidesGround = false;
			collidesTiles = false;
			trailColor = color;
			backColor = color;
			frontColor = Color.white;
			noseColor = nose;
			trailLength = 14;
			trailWidth = 1.8f;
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
			//one salvo of thirty missiles takes a second to leave, and uses a single round of ammo
			reload = 180f;
			rotateSpeed = 8f;
			recoil = 2.5f;
			inaccuracy = 8f;
			velocityRnd = 0.15f;
			consumeAmmoOnce = true;
			targetAir = true;
			targetGround = false;
			shoot = new ShootAlternate(5f){{
				shots = 30;
				shotDelay = 2f;
				barrels = 3;
			}};
			shootSound = mindustry.gen.Sounds.shootMissileLarge;
			coolant = consumeCoolant(0.2f);
			drawer = new DrawTurret();

			AAMissileBulletType silicon = missile(39f, 51f, 36f, Color.valueOf("8a94b8"), Color.valueOf("c4cce6"));
			silicon.reloadMultiplier = 1.2f;
			silicon.homingPower = 0.8f;

			AAMissileBulletType pyratite = missile(33f, 45f, 38f, Color.valueOf("ff9a3c"), Color.valueOf("ff5a1f"));
			pyratite.status = StatusEffects.burning;
			pyratite.statusDuration = 60f * 4f;
			pyratite.makeFire = true;
			pyratite.hitEffect = pyratite.despawnEffect = Fx.blastExplosion;

			//armour piercing: it goes through the first target
			AAMissileBulletType titanium = missile(52f, 22f, 24f, Color.valueOf("a8b4d8"), Color.valueOf("5f7bd1"));
			titanium.pierceArmor = true;
			titanium.pierce = true;
			titanium.pierceCap = 2;

			//heavy: a big blast
			AAMissileBulletType thorium = missile(36f, 96f, 52f, Color.valueOf("ff8aa8"), Color.valueOf("d9456f"));
			thorium.hitEffect = thorium.despawnEffect = Fx.massiveExplosion;

			//bursts into bomblets
			AAMissileBulletType plastanium = missile(30f, 42f, 36f, Color.valueOf("d8f27a"), Color.valueOf("9ac13a"));
			plastanium.fragBullets = 6;
			plastanium.fragBullet = new BasicBulletType(3.2f, 14f){{
				width = 5f;
				height = 11f;
				lifetime = 18f;
				collidesGround = false;
				backColor = Color.valueOf("d8f27a");
				frontColor = Color.white;
				homingPower = 0.2f;
				homingRange = 60f;
			}};

			//chain lightning on every hit
			AAMissileBulletType surge = missile(40f, 40f, 36f, Color.valueOf("f3e979"), Color.valueOf("ffb637"));
			surge.lightning = 3;
			surge.lightningLength = 9;
			surge.lightningDamage = 24f;
			surge.lightningColor = Color.valueOf("f3e979");

			ammo(
				Items.graphite, missile(33f, 39f, 32f, Color.valueOf("cfd6e6"), Color.white),
				Items.silicon, silicon,
				Items.pyratite, pyratite,
				Items.titanium, titanium,
				Items.thorium, thorium,
				Items.plastanium, plastanium,
				Items.surgeAlloy, surge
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
