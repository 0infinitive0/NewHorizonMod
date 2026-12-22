package newhorizon.expand.units.maw;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.math.Interp;
import arc.math.Mathf;
import arc.math.Rand;
import mindustry.entities.Effect;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;

/** The Abyssal Maw's effects. */
public class MawFx{
	private static final Rand rand = new Rand();

	/** The wave burst: a wall of water going out from the ship, with foam on its crest and spray thrown up. The rotation is the radius. */
	public static final Effect waveBurst = new Effect(55f, 1000f, e -> {
		float r = e.rotation;
		float fin = e.fin(Interp.pow3Out), fout = e.fout();
		Draw.z(Layer.flyingUnit + 1f);
		Draw.color(e.color, 0.3f * fout);
		Fill.circle(e.x, e.y, r * fin);
		Draw.color(e.color, fout);
		Lines.stroke(14f * fout + 1f);
		Lines.circle(e.x, e.y, r * fin);
		Draw.color(Color.white, fout * fout);
		Lines.stroke(5f * fout);
		Lines.circle(e.x, e.y, r * fin * 0.985f);
		Lines.stroke(2.5f * fout);
		Lines.circle(e.x, e.y, r * fin * 0.7f);
		rand.setSeed(e.id);
		for(int i = 0; i < 36; i++){
			float a = rand.random(360f), d = r * fin * rand.random(0.9f, 1.04f);
			Lines.stroke(2f * fout + 0.3f);
			Lines.lineAngle(e.x + Angles.trnsx(a, d), e.y + Angles.trnsy(a, d), a, 8f + 16f * fout);
		}
		Drawf.light(e.x, e.y, r * 1.6f * fout + 10f, e.color, 0.6f * fout);
		Draw.reset();
	});

	/** A shot turned away by the reactive plating: a flash on the hull and a ring that spreads. The rotation is the radius. */
	public static final Effect plateBlock = new Effect(26f, 400f, e -> {
		float r = e.rotation;
		Draw.z(Layer.flyingUnit + 1f);
		Draw.color(Color.white, e.color, e.fin());
		Lines.stroke(4f * e.fout() + 0.5f);
		Lines.circle(e.x, e.y, r * (0.8f + 0.35f * e.fin(Interp.pow2Out)));
		Draw.color(e.color, 0.22f * e.fout());
		Fill.circle(e.x, e.y, r * 0.8f);
		rand.setSeed(e.id);
		Draw.color(Color.white, e.color, e.fin());
		Lines.stroke(2f * e.fout() + 0.2f);
		for(int i = 0; i < 10; i++){
			float a = rand.random(360f), d = r * (0.8f + 0.6f * e.fin(Interp.pow2Out));
			Lines.lineAngle(e.x + Angles.trnsx(a, d), e.y + Angles.trnsy(a, d), a, 4f + 9f * e.fout());
		}
		Draw.reset();
	});

	/** Foam thrown off by the whirlpool. */
	public static final Effect whirlSpray = new Effect(34f, e -> {
		Draw.color(Color.white, e.color, e.fin());
		Draw.alpha(0.7f * e.fout());
		Fill.circle(e.x + Angles.trnsx(e.rotation, 6f * e.finpow()), e.y + Angles.trnsy(e.rotation, 6f * e.finpow()), 1.8f * e.fout() + 0.4f);
		Draw.reset();
	});

	private static final Color fireC = Color.valueOf("ff6a2a"), hotC = Color.valueOf("ffd27a"), smokeC = Color.valueOf("3a3434"), violetC = Color.valueOf("c58bff");

	/** The ICBM's blast: a white flash, a rolling fireball, a shock ring out to the blast radius, a column of dark smoke and sparks flying out. */
	public static final Effect icbmBlast = new Effect(80f, 700f, e -> {
		float fin = e.fin(), fout = e.fout();
		rand.setSeed(e.id);
		//smoke first, underneath: dark puffs that drift up and spread
		Draw.z(Layer.flyingUnit);
		for(int i = 0; i < 14; i++){
			float a = rand.random(360f), d = rand.random(10f, 70f) * e.fin(Interp.pow2Out);
			float rise = 26f * e.fin(Interp.pow2Out) * rand.random(0.5f, 1.2f);
			Draw.color(smokeC, 0.55f * fout * fout);
			Fill.circle(e.x + Angles.trnsx(a, d), e.y + Angles.trnsy(a, d) + rise, rand.random(12f, 22f) * (0.5f + 0.7f * e.fin(Interp.pow2Out)));
		}
		Draw.z(Layer.flyingUnit + 1f);
		//fireball: a big core and lobes thrown out of it
		Draw.color(hotC, fireC, fin);
		Draw.alpha(0.92f * fout);
		Fill.circle(e.x, e.y, 62f * e.fin(Interp.pow3Out));
		for(int i = 0; i < 10; i++){
			float a = rand.random(360f), d = 54f * e.fin(Interp.pow3Out) * rand.random(0.4f, 1f);
			Draw.color(hotC, fireC, fin * 0.8f + rand.random(0.2f));
			Draw.alpha(0.8f * fout);
			Fill.circle(e.x + Angles.trnsx(a, d), e.y + Angles.trnsy(a, d), rand.random(16f, 30f) * fout + 3f);
		}
		//white flash in the first moments
		float flash = Mathf.curve(fout, 0.8f, 1f);
		Draw.color(Color.white, flash);
		Fill.circle(e.x, e.y, 70f * flash);
		//shock ring
		Draw.color(Color.white, fireC, fin);
		Lines.stroke(7f * fout + 0.8f);
		Lines.circle(e.x, e.y, 98f * e.fin(Interp.pow2Out));
		Draw.color(fireC, 0.7f * fout);
		Lines.stroke(3f * fout);
		Lines.circle(e.x, e.y, 70f * e.fin(Interp.pow3Out));
		//sparks
		Draw.color(Color.white, hotC, fin);
		Lines.stroke(2.4f * fout + 0.3f);
		for(int i = 0; i < 26; i++){
			float a = rand.random(360f), d = e.fin(Interp.pow3Out) * rand.random(60f, 130f);
			Lines.lineAngle(e.x + Angles.trnsx(a, d), e.y + Angles.trnsy(a, d), a, 4f + 12f * fout);
		}
		Drawf.light(e.x, e.y, 230f * fout + 30f, fireC, 0.85f * fout);
		Draw.reset();
	});

	private static final Color holeC = Color.valueOf("c58bff"), holeDark = Color.valueOf("5a2fd0");

	/** The torpedo's wake: a faint puff of foam that is gone quickly. */
	public static final Effect torpedoWake = new Effect(22f, e -> {
		Draw.z(Layer.bullet - 1f);
		Draw.color(e.color, 0.3f * e.fout());
		Fill.circle(e.x, e.y, 1.2f + 2.4f * e.fin());
		Draw.reset();
	});

	/** A black hole opening where the shell hit: a ring falling into a dark point. */
	public static final Effect holeBirth = new Effect(40f, 400f, e -> {
		float fin = e.fin(), fout = e.fout();
		Draw.z(Layer.effect + 0.4f);
		Draw.color(holeC, fout);
		Lines.stroke(5f * fout + 0.5f);
		Lines.circle(e.x, e.y, 110f * e.fout(Interp.pow3Out));
		Draw.color(holeDark, 0.8f * fout);
		Fill.circle(e.x, e.y, 30f * fin * fout * 2f);
		Draw.color(Color.white, fout * fout);
		Fill.circle(e.x, e.y, 8f * fout);
		Drawf.light(e.x, e.y, 160f * fout + 20f, holeC, 0.7f * fout);
		Draw.reset();
	});

	/** The once-a-second pulse of a black hole: a ring that sweeps in from the edge. The rotation is the radius. */
	public static final Effect holePulse = new Effect(28f, 800f, e -> {
		Draw.z(Layer.effect + 0.3f);
		Draw.color(e.color, 0.7f * e.fout());
		Lines.stroke(4f * e.fout() + 0.5f);
		Lines.circle(e.x, e.y, e.rotation * e.fout(Interp.pow2In));
		Draw.reset();
	});

	/** A black hole going off: it folds into a point, then throws a violet shock wave out to the blast radius. The rotation is the radius. */
	public static final Effect holeBlast = new Effect(70f, 900f, e -> {
		float r = e.rotation, fin = e.fin(), fout = e.fout();
		rand.setSeed(e.id);
		Draw.z(Layer.effect + 0.6f);
		float flash = Mathf.curve(fout, 0.75f, 1f);
		Draw.color(Color.white, flash);
		Fill.circle(e.x, e.y, r * 0.35f * flash);
		Draw.color(e.color, 0.45f * fout);
		Fill.circle(e.x, e.y, r * e.fin(Interp.pow3Out));
		Draw.color(Color.white, e.color, fin);
		Lines.stroke(9f * fout + 1f);
		Lines.circle(e.x, e.y, r * e.fin(Interp.pow2Out));
		Draw.color(holeDark, 0.9f * fout);
		Lines.stroke(4f * fout);
		Lines.circle(e.x, e.y, r * 0.7f * e.fin(Interp.pow3Out));
		Draw.color(Color.white, e.color, fin);
		Lines.stroke(2.4f * fout + 0.3f);
		for(int i = 0; i < 30; i++){
			float a = rand.random(360f), d = e.fin(Interp.pow3Out) * r * rand.random(0.5f, 1.05f);
			Lines.lineAngle(e.x + Angles.trnsx(a, d), e.y + Angles.trnsy(a, d), a, 6f + 18f * fout);
		}
		Drawf.light(e.x, e.y, r * 1.5f * fout + 20f, e.color, 0.8f * fout);
		Draw.reset();
	});

	/** A pod missile's blast: a small fireball with a violet ring and a few sparks. */
	public static final Effect missileBlast = new Effect(32f, 160f, e -> {
		float fin = e.fin(), fout = e.fout();
		rand.setSeed(e.id);
		Draw.z(Layer.flyingUnit + 1f);
		Draw.color(hotC, fireC, fin);
		Draw.alpha(0.9f * fout);
		Fill.circle(e.x, e.y, 22f * e.fin(Interp.pow3Out));
		for(int i = 0; i < 5; i++){
			float a = rand.random(360f), d = 18f * e.fin(Interp.pow3Out) * rand.random(0.4f, 1f);
			Draw.color(hotC, fireC, fin);
			Draw.alpha(0.75f * fout);
			Fill.circle(e.x + Angles.trnsx(a, d), e.y + Angles.trnsy(a, d), rand.random(5f, 9f) * fout + 1f);
		}
		float flash = Mathf.curve(fout, 0.7f, 1f);
		Draw.color(Color.white, flash);
		Fill.circle(e.x, e.y, 15f * flash);
		Draw.color(violetC, 0.9f * fout);
		Lines.stroke(2.6f * fout + 0.3f);
		Lines.circle(e.x, e.y, 34f * e.fin(Interp.pow2Out));
		Draw.color(Color.white, violetC, fin);
		Lines.stroke(1.5f * fout + 0.2f);
		for(int i = 0; i < 9; i++){
			float a = rand.random(360f), d = e.fin(Interp.pow3Out) * rand.random(16f, 40f);
			Lines.lineAngle(e.x + Angles.trnsx(a, d), e.y + Angles.trnsy(a, d), a, 2f + 6f * fout);
		}
		Drawf.light(e.x, e.y, 70f * fout + 14f, fireC, 0.7f * fout);
		Draw.reset();
	});
}
