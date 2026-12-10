package newhorizon.expand.bullets.weather;

/**
 * What the Weather Crafter's target picker needs to know about a storm, to show it before it is fired: how big it is, and whether and how far
 * it travels along a heading the player can turn.
 */
public interface Storm{
	/** The radius of the area it covers, in world units. */
	float stormRadius();

	/** Whether it has a heading (a tornado walks along it, meteors come in along it) that the player can rotate before firing. */
	default boolean directional(){
		return false;
	}

	/** How far the storm's centre travels along its heading, in world units; zero if it stays where it is. */
	default float stormReach(){
		return 0f;
	}
}
