package ru.testylemonad.wayline.xaero;

/**
 * One vertex of the route as Xaero's map element pipeline sees it.
 *
 * <p>Besides its own position an element carries the world position of the
 * previous vertex: Xaero projects every vertex separately, so the painter
 * matches each element against the screen position it saw for that previous
 * vertex and draws the connecting segment between the two projections.
 *
 * @param x     block x of this vertex
 * @param y     block y of this vertex
 * @param z     block z of this vertex
 * @param prevX block x of the previous vertex (same as {@code x} for the first one)
 * @param prevZ block z of the previous vertex (same as {@code z} for the first one)
 * @param goal  the vertex marks the destination
 */
public record RouteMapElement(double x, double y, double z, double prevX, double prevZ, boolean goal) {
}
