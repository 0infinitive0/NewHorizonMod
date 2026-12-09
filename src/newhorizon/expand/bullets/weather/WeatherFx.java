package newhorizon.expand.bullets.weather;

import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Angles;
import arc.math.Mathf;
import arc.math.Rand;
import arc.math.geom.Vec2;
import mindustry.entities.Effect;
import mindustry.gen.Sounds;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;

/** The effects of the Weather Crafter: what a lightning bolt, a meteor, a drop of napalm and the crafter's own beam look like. */
public class WeatherFx{
	private static final Rand rand = new Rand();
	private static final int boltSteps = 10;
	private static final float[] bx = new float[boltSteps + 1], by = new float[boltSteps + 1];
	private static int thunderId = -1;

	/** A bolt of lightning from the cloud to the ground: the place is where it strikes, the rotation how high the cloud is. Forked, with a flash at both ends. */
	public static final Effect bolt = new Effect(30f, 700f, e -> {
		float top = e.rotation;
		rand.setSeed(e.id);
		//The path: from above, in jittery steps, to the strike.
		float sx = e.x + rand.range(34f);
		for(int i = 0; i <= boltSteps; i++){
			float t = i / (float)boltSteps;
			bx[i] = Mathf.lerp(sx, e.x, t) + (i == 0 || i == boltSteps ? 0f : rand.range(11f));
			by[i] = e.y + top * (1f - t);
		}
		//Flickers hard at first, then dies away.
		float a = e.fin() < 0.4f ? (rand.nextFloat() > 0.25f ? 1f : 0.45f) : e.fout() * 0.8f;
		Draw.z(Layer.flyingUnit + 2f);
		for(int pass = 0; pass < 2; pass++){
			Draw.color(pass == 0 ? e.color : Color.white, (pass == 0 ? 0.55f : 1f) * a);
			Lines.stroke(pass == 0 ? 5f * a + 1f : 2f * a + 0.6f);
			for(int i = 0; i < boltSteps; i++) Lines.line(bx[i], by[i], bx[i + 1], by[i + 1], false);
		}
		//Branches: from three of the joints, a few steps down and out.
		Lines.stroke(1.4f * a + 0.3f);
		Draw.color(e.color, Color.white, 0.5f);
		Draw.alpha(0.8f * a);
		for(int k = 0; k < 3; k++){
			int from = 2 + rand.random(boltSteps - 5);
			float px = bx[from], py = by[from], dir = rand.chance(0.5) ? 1f : -1f;
			for(int j = 0; j < 3; j++){
				float nx = px + dir * rand.random(6f, 15f), ny = py - rand.random(8f, 18f);
				Lines.line(px, py, nx, ny, false);
				px = nx;
				py = ny;
			}
		}
		//Where it leaves the cloud, the cloud lights up; where it lands, a white flash and sparks.
		Draw.blend(Blending.additive);
		Draw.color(e.color, 0.45f * a);
		Fill.circle(sx, e.y + top, 40f * a + 8f);
		Draw.color(Color.white, 0.7f * e.fout() * e.fout());
		Fill.circle(e.x, e.y, 16f * e.fout() + 3f);
		Draw.blend();
		Draw.color(e.color, e.fout());
		Lines.stroke(1.5f * e.fout());
		Lines.circle(e.x, e.y, 6f + 26f * e.finpow());
		Angles.randLenVectors(e.id, 7, 5f + 24f * e.finpow(), (x, y) -> Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 1f + 4f * e.fout()));
		Drawf.light(e.x, e.y, 110f * e.fout(), e.color, 0.9f);
		Draw.reset();
	});

	/** The shake and the thunder of a strike, once, wherever the camera is. */
	public static final Effect thunder = new Effect(2f, 100f, e -> {
		if(thunderId == e.id) return;
		thunderId = e.id;
		Effect.shake(2.5f, 10f, e.x, e.y);
		Sounds.shootArc.at(e.x, e.y, 1.1f, 0.7f);
	});

	/** A meteor lands: a white shock ring, a hot light, flung embers. The rotation is the size of the blast. */
	public static final Effect meteorLand = new Effect(50f, 400f, e -> {
		Draw.z(Layer.effect + 1f);
		Draw.color(Color.white, 0.6f * e.fout());
		Lines.stroke(2.4f * e.fout());
		Lines.circle(e.x, e.y, e.rotation * (0.3f + 1.4f * e.finpow()));
		Draw.blend(Blending.additive);
		Draw.color(e.color, 0.5f * e.fout());
		Fill.circle(e.x, e.y, e.rotation * 0.9f * e.fout());
		Draw.blend();
		Draw.color(Color.white, e.color, e.fin());
		Angles.randLenVectors(e.id, 14, e.rotation * 1.6f * e.finpow(), (x, y) -> Lines.lineAngle(e.x + x, e.y + y + 2f * e.fin(), Mathf.angle(x, y), 1.5f + 4f * e.fout()));
		Drawf.light(e.x, e.y, e.rotation * 3.5f * e.fout(), e.color, 0.8f);
		Draw.reset();
	});

	/** The mark a meteor or a bolt leaves on the ground, glowing at first and fading over several seconds. The rotation is its radius. */
	public static final Effect scorch = new Effect(380f, 120f, e -> {
		float a = e.fout() * e.fout();
		rand.setSeed(e.id);
		Draw.z(Layer.debris + 0.6f);
		Draw.color(Color.black, 0.4f * a);
		for(int i = 0; i < 5; i++) Fill.circle(e.x + rand.range(e.rotation * 0.35f), e.y + rand.range(e.rotation * 0.35f), e.rotation * rand.random(0.3f, 0.55f));
		float hot = 1f - Mathf.curve(e.fin(), 0f, 0.25f);
		if(hot > 0.01f){
			Draw.blend(Blending.additive);
			Draw.color(e.color, 0.45f * hot);
			Fill.circle(e.x, e.y, e.rotation * 0.4f);
			Draw.blend();
		}
		Draw.reset();
	});

	/** Dust thrown up by an earthquake: a brown puff that rises and spreads. */
	public static final Effect quakeDust = new Effect(60f, 80f, e -> {
		Draw.z(Layer.effect);
		Draw.color(e.color, Color.gray, 0.5f);
		Draw.alpha(0.35f * e.fout());
		Fill.circle(e.x, e.y + 12f * e.finpow(), 3f + 9f * e.finpow());
		Angles.randLenVectors(e.id, 3, 4f + 10f * e.finpow(), (x, y) -> Fill.circle(e.x + x, e.y + y + 6f * e.fin(), 1.5f * e.fout()));
		Draw.reset();
	});

	/** A drop of napalm landing: a ring, a few droplets and a lick of flame. */
	public static final Effect dropSplash = new Effect(24f, 80f, e -> {
		Draw.z(Layer.effect);
		Draw.color(e.color, 0.8f * e.fout());
		Lines.stroke(1.2f * e.fout());
		Lines.circle(e.x, e.y, 2f + 7f * e.finpow());
		Angles.randLenVectors(e.id, 4, 3f + 9f * e.finpow(), (x, y) -> Fill.circle(e.x + x, e.y + y * 0.7f, 1.2f * e.fout()));
		Draw.blend(Blending.additive);
		Draw.color(Color.white, e.color, e.fin());
		Draw.alpha(0.8f * e.fout());
		Fill.circle(e.x, e.y + 3f * e.finpow(), 2.8f * e.fout());
		Draw.blend();
		Drawf.light(e.x, e.y, 22f * e.fout(), e.color, 0.5f);
		Draw.reset();
	});

	/**
	 * The spark that ends a napalm rain: a bright streak falls from the cloud, flashes where it lands and a ring of fire runs out over the
	 * ground. The rotation is how far the ring reaches.
	 */
	public static final Effect napalmSpark = new Effect(70f, 2000f, e -> {
		float fall = Mathf.curve(e.fin(), 0f, 0.25f);
		Draw.z(Layer.effect + 1f);
		Draw.blend(Blending.additive);
		if(fall < 1f){
			Draw.color(Color.white, e.color, fall);
			Lines.stroke(2.2f);
			Lines.line(e.x, e.y + 160f * (1f - fall), e.x, e.y + 160f * (1f - fall) + 40f);
		}else{
			float t = (e.fin() - 0.25f) / 0.75f;
			Draw.color(Color.white, e.color, t);
			Draw.alpha(1f - t);
			Fill.circle(e.x, e.y, 14f * (1f - t) + 4f);
			Lines.stroke(3f * (1f - t));
			Lines.circle(e.x, e.y, e.rotation * Mathf.pow(t, 0.7f));
			Angles.randLenVectors(e.id, 18, e.rotation * Mathf.pow(t, 0.7f), (x, y) -> Fill.circle(e.x + x, e.y + y, 2f * (1f - t)));
			Drawf.light(e.x, e.y, 120f * (1f - t), e.color, 0.8f);
		}
		Draw.blend();
		Draw.reset();
	});

	/** The crafter's beam to its target when it fires: a bright pulse runs along it. The place is the crafter, the data a {@link Vec2} (the target). */
	public static final Effect beam = new Effect(40f, 1e6f, e -> {
		if(!(e.data instanceof Vec2)) return;
		Vec2 to = (Vec2)e.data;
		Draw.z(Layer.effect + 2f);
		Draw.blend(Blending.additive);
		Draw.color(e.color, 0.45f * e.fout());
		Lines.stroke(7f * e.fout());
		Lines.line(e.x, e.y, to.x, to.y, false);
		Draw.color(Color.white, 0.8f * e.fout());
		Lines.stroke(2.2f * e.fout());
		Lines.line(e.x, e.y, to.x, to.y, false);
		float p = e.finpow();
		Fill.circle(Mathf.lerp(e.x, to.x, p), Mathf.lerp(e.y, to.y, p), 6f * e.fout() + 1f);
		Fill.circle(e.x, e.y, 12f * e.fout());
		Draw.blend();
		Draw.color(e.color, e.fout());
		Lines.stroke(2f * e.fout());
		Lines.circle(to.x, to.y, 8f + 40f * e.finpow());
		Draw.reset();
	});
}
