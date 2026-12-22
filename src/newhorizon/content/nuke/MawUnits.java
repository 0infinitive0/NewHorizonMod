package newhorizon.content.nuke;

import arc.graphics.Color;
import arc.struct.Seq;
import mindustry.ai.UnitStance;
import mindustry.content.Fx;
import mindustry.entities.abilities.ShieldRegenFieldAbility;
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
import newhorizon.expand.units.maw.AutoWeapon;
import newhorizon.expand.units.maw.HoldIcbmStance;
import newhorizon.expand.units.maw.HoleShellBulletType;
import newhorizon.expand.units.maw.MawHoleBulletType;
import newhorizon.expand.units.maw.MawFx;
import newhorizon.expand.units.maw.PlatingAbility;
import newhorizon.expand.units.maw.RampWeapon;
import newhorizon.expand.units.maw.StanceWeapon;
import newhorizon.expand.units.maw.TorpedoWeapon;
import newhorizon.expand.units.maw.WaveBurstAbility;
import newhorizon.expand.units.maw.WhirlpoolAbility;
import newhorizon.expand.units.unitType.NHUnitType;
import newhorizon.expand.zmodular.MawEntity;

/**
 * The Abyssal Maw: one to a team, a slow battleship with huge health and armour. It reaches out with intercontinental missiles, then heavy
 * artillery and missile volleys, then flak and machine guns; up close its whirlpool and wave burst grind down whatever floats or walks beside
 * it. Point defence and a healing beam look after the ship and its friends, and reactive plating turns away whole shots. Continuous lasers and
 * damage over time (which wears the plating down fast) are what hurt it. It is made in the Abyssal Dock.
 */
public class MawUnits{
	public static NHUnitType abyssalMaw;
	/** The Hold ICBMs button: a Maw under orders keeps its intercontinental missiles to itself while it is on. */
	public static HoldIcbmStance holdIcbm;
	/** The intercontinental missile the cannon used to fire. Kept, but no weapon carries it now; the black hole cannon took its place. */
	public static BulletType icbmShot;
	/** The black hole and the shell that carries it. */
	public static BulletType blackHole, holeShell;

	public static void load(){
		holdIcbm = new HoldIcbmStance();

		//Force fields and unit shields take this share of a whole blast: half for missiles (ICBM and pods), 70% for artillery shells.
		float shieldShare = 0.5f, shellShieldShare = 0.7f;
		Color foam = Color.valueOf("8fe3ff"), glow = Color.valueOf("7fe0ff");
		//Every kind of shot has its own colour, shape and trail, so they can be told apart at a glance.
		Color icbmC = Color.valueOf("ff6a2a"), shellC = Color.valueOf("5fd0ff"), missileC = Color.valueOf("c58bff"), flakC = Color.valueOf("b8ff5c"), gunC = Color.valueOf("ff9a2a");

		//Intercontinental: three heavy homing missiles, a long way. Slow, so they can be shot down or dodged,
		//but whatever they hit pays in full: a shield takes the whole blast, not only the 700 of the impact.
		BulletType icbm = icbmShot = new MissileBulletType(3f, 700f, NewHorizon.name("maw-icbm-shot")){{
			lifetime = 363f;
			width = 24f;
			height = 64f;
			splashDamage = 2600f;
			splashDamageRadius = 90f;
			shieldDamageMultiplier = shieldShare * (damage + splashDamage) / damage;
			buildingDamageMultiplier = 1.3f;
			homingPower = 0.05f;
			homingRange = 280f;
			trailLength = 38;
			trailWidth = 4.6f;
			trailColor = Color.valueOf("ff9a52");
			backColor = lightColor = hitColor = icbmC;
			frontColor = Color.white;
			collidesAir = false;
			hitEffect = despawnEffect = MawFx.icbmBlast;
			hitShake = despawnShake = 10f;
			hitSound = despawnSound = Sounds.explosion;
			shootEffect = Fx.shootBig;
			smokeEffect = Fx.shootBigSmoke;
		}};

		//The black hole cannon: a slow shell that does no damage. Where it hits or ends it lets go of a black hole that drifts to the nearest enemy
		//unit (or stays put when there is none), drags enemy units in, hurts every unit and block it reaches once a second, then goes off.
		Color holeC = Color.valueOf("c58bff");
		blackHole = new MawHoleBulletType(){{
			radius = 220f;
			seekRange = 800f;
			unitPulse = 250f;
			blockPulse = 150f;
			pullEdge = 0.15f;
			pullCenter = 2.2f;
			minMassScale = 0.5f;
			innerFraction = 0.35f;
			innerMult = 2f;
			blastRadius = 200f;
			blastDamage = 3000f;
			lifetime = 60f * 15f;
		}};
		holeShell = new HoleShellBulletType(3f, NewHorizon.name("maw-hole-shot")){{
			hole = blackHole;
			lifetime = 363f;
			width = 26f;
			height = 52f;
			homingPower = 0.05f;
			homingRange = 280f;
			trailLength = 38;
			trailWidth = 5f;
			trailColor = Color.valueOf("8a4bff");
			backColor = lightColor = hitColor = holeC;
			frontColor = Color.white;
			hitEffect = despawnEffect = MawFx.holeBirth;
			hitSound = despawnSound = Sounds.explosion;
			shootEffect = Fx.shootBig;
			smokeEffect = Fx.shootBigSmoke;
		}};

		//A shell has no impact damage, so the shield damage is read straight from the blast.
		BulletType shell = new ArtilleryBulletType(5.5f, 0f, NewHorizon.name("maw-shell-shot")){
			@Override
			public float shieldDamage(Bullet b){
				return (b.damage + splashDamage * b.damageMultiplier()) * shieldDamageMultiplier;
			}

			{
				shieldDamageMultiplier = shellShieldShare;
				lifetime = 115f;
				width = 15f;
				height = 27f;
				splashDamage = 250f;
				splashDamageRadius = 55f;
				buildingDamageMultiplier = 1.5f;
				collidesAir = false;
				trailLength = 18;
				trailWidth = 3f;
				trailColor = backColor = lightColor = hitColor = shellC;
				frontColor = Color.white;
				hitEffect = despawnEffect = Fx.massiveExplosion;
				hitShake = despawnShake = 4f;
				hitSound = despawnSound = Sounds.explosion;
				shootEffect = Fx.shootBig;
			}
		};

		//Pod missiles reach a bit less far than the artillery (538 against 632).
		BulletType missile = new MissileBulletType(4.8f, 30f, NewHorizon.name("maw-missile-shot")){{
			lifetime = 112f;
			width = 9f;
			height = 23f;
			splashDamage = 170f;
			splashDamageRadius = 38f;
			shieldDamageMultiplier = shieldShare * (damage + splashDamage) / damage;
			homingPower = 0.08f;
			homingRange = 200f;
			weaveScale = 7f;
			weaveMag = 1.4f;
			trailLength = 18;
			trailWidth = 2.2f;
			trailColor = Color.valueOf("c9a0ff");
			backColor = lightColor = hitColor = missileC;
			frontColor = Color.white;
			hitEffect = despawnEffect = MawFx.missileBlast;
			hitSound = despawnSound = Sounds.explosion;
			shootEffect = Fx.shootSmall;
			smokeEffect = Fx.shootSmallSmoke;
		}};

		//The little shards a flak shell bursts into.
		BulletType flakFrag = new BasicBulletType(3.4f, 16f){{
			lifetime = 22f;
			width = 4f;
			height = 10f;
			collidesGround = false;
			backColor = lightColor = hitColor = trailColor = flakC;
			frontColor = Color.white;
			trailLength = 5;
			trailWidth = 1.1f;
			hitEffect = Fx.hitBulletColor;
			despawnEffect = Fx.none;
			shootEffect = Fx.none;
			smokeEffect = Fx.none;
		}};

		BulletType flak = new FlakBulletType(5.6f, 8f){{
			sprite = NewHorizon.name("maw-flak-shot");
			lifetime = 66f;
			width = 10f;
			height = 19f;
			splashDamage = 100f;
			splashDamageRadius = 68f;
			scaledSplashDamage = true;
			explodeRange = 60f;
			collidesGround = false;
			fragBullets = 9;
			fragBullet = flakFrag;
			fragVelocityMin = 0.5f;
			fragVelocityMax = 1.2f;
			trailLength = 8;
			trailWidth = 1.6f;
			backColor = lightColor = hitColor = trailColor = flakC;
			frontColor = Color.white;
			hitEffect = despawnEffect = Fx.flakExplosionBig;
			shootEffect = Fx.shootSmall;
		}};

		//Machine gun: a fast tracer with an orange glow.
		BulletType gun = new BasicBulletType(24f, 22f, NewHorizon.name("maw-gun-shot")){{
			//264 out: well short of the flak's 370.
			lifetime = 11f;
			width = 6f;
			height = 21f;
			shrinkY = 0f;
			trailLength = 7;
			trailWidth = 1.5f;
			backColor = lightColor = hitColor = trailColor = gunC;
			frontColor = Color.white;
			hitEffect = Fx.hitBulletColor;
			despawnEffect = Fx.none;
			shootEffect = Fx.shootSmall;
			smokeEffect = Fx.none;
		}};

		//A torpedo launch: the shot is the torpedo unit itself, which swims off to the nearest enemy ship.
		BulletType torpedoShot = new BulletType(0f, 0f){{
			spawnUnit = TorpedoUnits.torpedo;
			rangeOverride = 740f;
			hittable = false;
			absorbable = false;
			collides = false;
			instantDisappear = true;
			hitEffect = despawnEffect = Fx.none;
			shootEffect = Fx.shootBig;
			smokeEffect = Fx.shootBigSmoke;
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
			stances = Seq.with(UnitStance.stop, UnitStance.holdFire, UnitStance.pursueTarget, UnitStance.patrol, holdIcbm);

			//Close range: the whirlpool and the wave burst.
			abilities.add(new WhirlpoolAbility(){{
				radius = 220f;
				color = Color.valueOf("5fd0ff");
			}});
			abilities.add(new WaveBurstAbility(){{
				radius = 280f;
				color = foam;
			}});
			//Reactive plating: four whole shots, one charge back a second, half a second untouchable when one goes.
			abilities.add(new PlatingAbility(){{
				color = glow;
			}});
			//Shield regeneration: it keeps a shield up on itself and on every friendly unit near it, 100 a second up to 4000.
			abilities.add(new ShieldRegenFieldAbility(100f, 4000f, 60f, 360f));
			abilities.add(new OnePerTeamAbility());

			//Extra long range: the black hole cannon (the old intercontinental missile mount), one shell every ten seconds.
			//The Hold ICBMs button (now: hold the black hole cannon) keeps it quiet for a Maw under orders. They are the one weapon a pilot still aims and fires
			//by hand: every other gun, pod and turret aims itself while the Maw is flown.
			weapons.add(new StanceWeapon(NewHorizon.name("maw-hole-cannon")){{
				holdStance = holdIcbm;
				x = 0f;
				y = 60f;
				mirror = false;
				rotate = true;
				rotateSpeed = 2.4f;
				reload = 600f;
				recoil = 5f;
				shootY = 14f;
				shootCone = 25f;
				inaccuracy = 2f;
				shootSound = Sounds.shootMissileLarge;
				bullet = holeShell;
			}});
			//Long range: volleys of four artillery shells on the centreline, and missile volleys of twelve from the pods aft.
			float[] shellY = {22f, -12f};
			for(float sy : shellY){
				weapons.add(new AutoWeapon(NewHorizon.name("maw-artillery")){{
					x = 0f;
					y = sy;
					mirror = false;
					rotate = true;
					rotateSpeed = 3f;
					reload = 140f;
					recoil = 8f;
					shootY = 16f;
					shootCone = 22f;
					inaccuracy = 2.5f;
					velocityRnd = 0.1f;
					shootSound = Sounds.shootArtillery;
					//A volley of four, fanned out so it lands in a patch.
					shoot = new ShootSpread(4, 4f){{ shotDelay = 7f; }};
					bullet = shell;
				}});
			}
			weapons.add(new AutoWeapon(NewHorizon.name("maw-missile")){{
				x = 17f;
				y = -70f;
				mirror = true;
				alternate = false;
				rotate = true;
				rotateSpeed = 3.2f;
				reload = 150f;
				recoil = 3f;
				shootY = 8f;
				shootCone = 60f;
				inaccuracy = 9f;
				velocityRnd = 0.2f;
				shootSound = Sounds.shootMissile;
				shoot = new ShootSpread(12, 8f){{ shotDelay = 2.5f; }};
				bullet = missile;
			}});
			//Torpedo tubes aft on the centreline: they sense enemy ships within 740, beyond the Omura's 496, and launch a pair of torpedoes at the nearest, which then swim
			//after any ship they can see. They do nothing against anything that is not afloat, and are never fired by hand.
			float[] tubeY = {-52f, -76f};
			for(float ty : tubeY){
				weapons.add(new TorpedoWeapon(NewHorizon.name("maw-torpedo")){{
					x = 0f;
					y = ty;
					mirror = false;
					rotate = true;
					rotateSpeed = 4f;
					reload = 300f;
					recoil = 2f;
					shootY = 12f;
					shootCone = 30f;
					inaccuracy = 2f;
					shootSound = Sounds.shootMissile;
					shoot = new ShootSpread(2, 10f){{ shotDelay = 10f; }};
					bullet = torpedoShot;
				}});
			}
			//Mid range: flak against anything that flies, three shells to a shot, and fast machine guns.
			float[][] flaks = {{22f, 14f}, {22f, -40f}};
			for(float[] f : flaks){
				weapons.add(new AutoWeapon(NewHorizon.name("maw-flak")){{
					x = f[0];
					y = f[1];
					mirror = true;
					alternate = true;
					rotate = true;
					rotateSpeed = 10f;
					reload = 14f;
					recoil = 3f;
					shootY = 8f;
					inaccuracy = 4f;
					velocityRnd = 0.08f;
					shootCone = 30f;
					shootSound = Sounds.shootScatter;
					shoot = new ShootSpread(3, 7f);
					bullet = flak;
				}});
			}
			//The machine guns start slow and spin up over five seconds of fire, to twenty shots a second each.
			float[][] guns = {{17f, 44f}, {24f, -8f}, {19f, -84f}};
			for(float[] g : guns){
				weapons.add(new RampWeapon(NewHorizon.name("maw-gun")){{
					x = g[0];
					y = g[1];
					mirror = true;
					alternate = false;
					rotate = true;
					rotateSpeed = 12f;
					//a mirrored pair doubles this: each gun starts at 4 shots a second
					reload = 7.5f;
					rampSpeed = 5f;
					linearWarmup = true;
					shootWarmupSpeed = 1f / 300f;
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
				x = 17f;
				y = -26f;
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
