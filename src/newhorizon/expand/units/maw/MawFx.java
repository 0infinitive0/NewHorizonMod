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
}
