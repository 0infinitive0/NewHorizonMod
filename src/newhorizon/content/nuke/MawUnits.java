package newhorizon.content.nuke;

import arc.graphics.Color;
import arc.struct.Seq;
import mindustry.content.Fx;
import mindustry.entities.bullet.ArtilleryBulletType;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.bullet.BulletType;
import mindustry.entities.bullet.FlakBulletType;
import mindustry.entities.bullet.MissileBulletType;
import mindustry.entities.pattern.ShootSpread;
import mindustry.gen.Bullet;
import mindustry.gen.Sounds;
import mindustry.type.Weapon;
import mindustry.type.weapons.PointDefenseWeapon;
import mindustry.type.weapons.RepairBeamWeapon;
import newhorizon.NewHorizon;
import newhorizon.expand.units.crab.OnePerTeamAbility;
import newhorizon.expand.units.maw.PlatingAbility;
import newhorizon.expand.units.maw.RampWeapon;
import newhorizon.expand.units.maw.WaveBurstAbility;
import newhorizon.expand.units.maw.WhirlpoolAbility;
import newhorizon.expand.units.unitType.NHUnitType;
import newhorizon.expand.zmodular.MawEntity;

/**
 * The Abyssal Maw: one to a team, a slow battleship with huge health and armour. It reaches out with intercontinental missiles, then heavy
 * artillery and missile volleys, then flak and machine guns; up close its whirlpool and wave burst grind down whatever floats or walks beside
 * it. Point defence and a healing beam look after the ship and its friends, and reactive plating turns away whole shots. Continuous lasers and
 * damage over time are what hurt it. It is made in the Abyssal Dock.
 */
public class MawUnits{
	public static NHUnitType abyssalMaw;

	public static void load(){
		//Force fields and unit shields take this share of a missile's or shell's whole blast.
		float shieldShare = 0.7f;
		Color deep = Color.valueOf("2a7fa8"), foam = Color.valueOf("8fe3ff"), glow = Color.valueOf("7fe0ff");

		//Intercontinental: three heavy homing missiles, a long way. Slow, so they can be shot down or dodged,
		//but whatever they hit pays in full: a shield takes the whole blast, not only the 700 of the impact.
		BulletType icbm = new MissileBulletType(3f, 700f){{
			lifetime = 363f;
			width = 18f;
			height = 40f;
			splashDamage = 2600f;
			splashDamageRadius = 90f;
			shieldDamageMultiplier = shieldShare * (damage + splashDamage) / damage;
			buildingDamageMultiplier = 1.3f;
			homingPower = 0.05f;
			homingRange = 280f;
			trailLength = 28;
			trailWidth = 3.2f;
			trailColor = backColor = lightColor = hitColor = foam;
			frontColor = Color.white;
			collidesAir = false;
			hitEffect = despawnEffect = Fx.massiveExplosion;
			hitShake = despawnShake = 8f;
			hitSound = despawnSound = Sounds.explosion;
			shootEffect = Fx.shootBig;
			smokeEffect = Fx.shootBigSmoke;
		}};

		//A shell has no impact damage, so the shield damage is read straight from the blast.
		BulletType shell = new ArtilleryBulletType(5.5f, 0f){
			@Override
			public float shieldDamage(Bullet b){
				return (b.damage + splashDamage * b.damageMultiplier()) * shieldDamageMultiplier;
			}
		{
			shieldDamageMultiplier = shieldShare;
			lifetime = 115f;
			width = height = 22f;
			splashDamage = 1800f;
			splashDamageRadius = 75f;
			buildingDamageMultiplier = 1.5f;
			collidesAir = false;
			trailLength = 18;
			trailWidth = 3f;
			trailColor = backColor = lightColor = hitColor = foam;
			frontColor = Color.white;
			hitEffect = despawnEffect = Fx.massiveExplosion;
			hitShake = despawnShake = 6f;
			hitSound = despawnSound = Sounds.explosion;
			shootEffect = Fx.shootBig;
		}
		};

		BulletType missile = new MissileBulletType(4.8f, 30f){{
			lifetime = 125f;
			width = 8f;
			height = 16f;
			splashDamage = 170f;
			splashDamageRadius = 38f;
			shieldDamageMultiplier = shieldShare * (damage + splashDamage) / damage;
			homingPower = 0.08f;
			homingRange = 200f;
			weaveScale = 7f;
			weaveMag = 1.4f;
			trailLength = 14;
			trailWidth = 1.8f;
			trailColor = backColor = lightColor = hitColor = foam;
			frontColor = Color.white;
			hitEffect = despawnEffect = Fx.blastExplosion;
			shootEffect = Fx.shootSmall;
			smokeEffect = Fx.shootSmallSmoke;
		}};

		BulletType flak = new FlakBulletType(5.6f, 8f){{
			lifetime = 66f;
			width = 8f;
			height = 14f;
			splashDamage = 150f;
			splashDamageRadius = 68f;
			scaledSplashDamage = true;
			explodeRange = 60f;
			collidesGround = false;
			backColor = lightColor = hitColor = trailColor = Color.valueOf("ffcf6a");
			frontColor = Color.white;
			hitEffect = despawnEffect = Fx.flakExplosionBig;
			shootEffect = Fx.shootSmall;
		}};

		BulletType gun = new BasicBulletType(24f, 38f){{
			lifetime = 14f;
			width = 5f;
			height = 13f;
			backColor = lightColor = hitColor = trailColor = Color.valueOf("ffe9a8");
			frontColor = Color.white;
			hitEffect = Fx.hitBulletColor;
			despawnEffect = Fx.none;
			shootEffect = Fx.shootSmall;
			smokeEffect = Fx.none;
		}};

		abyssalMaw = new NHUnitType("abyssal-maw"){{
			constructor = MawEntity::new;
			naval = true;
			outlineColor = Color.valueOf("14202a");
			drawCell = false;
			allowedInPayloads = false;
			hitSize = 100f;
			health = 160000f;
			armor = 45f;
			speed = 0.32f;
			accel = 0.04f;
			drag = 0.14f;
			rotateSpeed = 0.55f;
			faceTarget = false;
			knockbackMultiplier = 0f;
			trailLength = 46;
			waveTrailX = 20f;
			waveTrailY = -74f;
			trailScl = 3.4f;
			engineSize = 0f;
			useUnitCap = true;

			//Close range: the whirlpool and the wave burst.
			abilities.add(new WhirlpoolAbility(){{
				radius = 300f;
				color = Color.valueOf("5fd0ff");
			}});
			abilities.add(new WaveBurstAbility(){{
				radius = 380f;
				color = foam;
			}});
			//Reactive plating: four whole shots, one charge back a second, half a second untouchable when one goes.
			abilities.add(new PlatingAbility(){{
				color = glow;
			}});
			abilities.add(new OnePerTeamAbility());

			//Extra long range: the intercontinental missiles, three at a time.
			weapons.add(new Weapon(NewHorizon.name("maw-icbm")){{
				x = 0f;
				y = 52f;
				mirror = false;
				rotate = true;
				rotateSpeed = 2.4f;
				reload = 600f;
				recoil = 5f;
				shootY = 14f;
				shootCone = 25f;
				inaccuracy = 2f;
				shootSound = Sounds.shootMissileLarge;
				shoot = new ShootSpread(3, 7f){{ shotDelay = 12f; }};
				bullet = icbm;
			}});
			//Long range: heavy artillery, and missile volleys of twelve.
			float[] shellY = {22f, -12f};
				for(float sy : shellY){
					weapons.add(new Weapon(NewHorizon.name("maw-artillery")){{
						x = 0f;
						y = sy;
						mirror = false;
						rotate = true;
						rotateSpeed = 3f;
						reload = 140f;
						recoil = 8f;
						shootY = 16f;
						shootCone = 12f;
						inaccuracy = 1.5f;
						shootSound = Sounds.shootArtillery;
						bullet = shell;
					}});
				}
				weapons.add(new Weapon(NewHorizon.name("maw-missile")){{
				x = 24f;
				y = -34f;
				mirror = true;
				alternate = false;
				rotate = true;
				rotateSpeed = 3.2f;
				reload = 150f;
				recoil = 3f;
				shootY = 8f;
				shootCone = 30f;
				shootSound = Sounds.shootMissile;
				shoot = new ShootSpread(12, 3.5f){{ shotDelay = 2.5f; }};
				bullet = missile;
			}});
			//Mid range: flak against anything that flies, and fast machine guns.
			weapons.add(new Weapon(NewHorizon.name("maw-flak")){{
				x = 27f;
				y = 34f;
				mirror = true;
				alternate = true;
				rotate = true;
				rotateSpeed = 10f;
				reload = 14f;
				recoil = 3f;
				shootY = 8f;
				inaccuracy = 3f;
				shootCone = 25f;
				shootSound = Sounds.shootScatter;
				bullet = flak;
			}});
			weapons.add(new Weapon(NewHorizon.name("maw-flak")){{
				x = 28f;
				y = -8f;
				mirror = true;
				alternate = true;
				rotate = true;
				rotateSpeed = 10f;
				reload = 14f;
				recoil = 3f;
				shootY = 8f;
				inaccuracy = 3f;
				shootCone = 25f;
				shootSound = Sounds.shootScatter;
				bullet = flak;
			}});
			float[][] guns = {{17f, 44f}, {24f, -8f}, {19f, -84f}};
			for(float[] g : guns){
				weapons.add(new RampWeapon(NewHorizon.name("maw-gun")){{
					x = g[0];
					y = g[1];
					mirror = true;
					alternate = false;
					rotate = true;
					rotateSpeed = 12f;
					reload = 8f;
					rampSpeed = 3f;
					recoil = 1.5f;
					shootY = 9f;
					inaccuracy = 2.5f;
					shootCone = 25f;
					shootSound = Sounds.shoot;
					bullet = gun;
				}});
			}
			//Point defence: it shoots down what is thrown at it.
			float[][] pds = {{20f, 30f}, {10f, -92f}};
			for(float[] p : pds){
				weapons.add(new PointDefenseWeapon(NewHorizon.name("maw-pd")){{
					x = p[0];
					y = p[1];
					mirror = true;
					controllable = false;
					autoTarget = true;
					reload = 7f;
					targetInterval = 7f;
					targetSwitchInterval = 9f;
					color = foam;
					bullet = new BulletType(){{
						shootEffect = Fx.sparkShoot;
						hitEffect = Fx.pointHit;
						maxRange = 260f;
						damage = 70f;
					}};
				}});
			}
			//The healing beam: it only mends what is on its side.
			weapons.add(new RepairBeamWeapon(NewHorizon.name("maw-heal")){{
				x = 11f;
				y = -8f;
				mirror = true;
				controllable = false;
				autoTarget = true;
				targetUnits = true;
				targetBuildings = true;
				repairSpeed = 6f;
				fractionRepairSpeed = 0.002f;
				beamWidth = 1.1f;
				pulseRadius = 8f;
				reload = 2f;
				shootY = 8f;
				laserColor = healColor = Color.valueOf("9bffc8");
				bullet = new BulletType(){{
					maxRange = 240f;
				}};
			}});
		}};
	}
}
